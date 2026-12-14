package io.github.covershift.audioem

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ScrollView

/** This source exists only in the separate isolated-bench build type. */
class BenchActivity : Activity() {
    private val main = Handler(Looper.getMainLooper())
    private lateinit var status: TextView
    private var active: ServiceConnection? = null
    private var attempted = false
    private var timeout: Runnable? = null
    private var generation = 0
    private val daemon = ComponentName(ZlinkProbe.PACKAGE,
        "com.zjinnova.android.zlink.features.service.DaemonService")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24,20,24,20) }
        setContentView(ScrollView(this).apply { addView(layout) })
        layout.addView(TextView(this).apply {
            text = "0.1.5 — BANCO AISLADO EXCLUSIVAMENTE\nNo instalar ni ejecutar conectado al vehículo o CAN.\nUna prueba por apertura. Sin RPC de fabricante."
            textSize = 20f
        })
        status = TextView(this).apply { textSize = 17f; text = "Sin prueba"; setTextIsSelectable(true) }
        layout.addView(status)
        fun button(label: String, action: () -> Unit) {
            layout.addView(Button(this).apply { text = label; setOnClickListener { action() } })
        }
        button("Probar Binder simulado") {
            startProbe(Intent(this,BenchFixtureService::class.java), Context.BIND_AUTO_CREATE, "FIXTURE", false)
        }
        button("DaemonService — solo banco desconectado") {
            AlertDialog.Builder(this)
                .setTitle("Confirmar banco aislado")
                .setMessage("El enlace Binder puede ejecutar onBind del fabricante. Solo continuar si la radio está físicamente desconectada del vehículo y del CAN. No se inicia ZLINK ni se invocan métodos AIDL propietarios.")
                .setNegativeButton("Cancelar",null)
                .setPositiveButton("Confirmo banco aislado") { _,_ ->
                    if (vendorPreflight()) startProbe(Intent(PermissionProbe.ACTION).setComponent(daemon), 0, "ZLINK", true)
                    else status.text = "PREFLIGHT_BLOCKED | no conexión"
                }.show()
        }
        button("Cancelar y desconectar") { finishProbe("CANCELLED", generation) }
    }

    @Suppress("DEPRECATION")
    private fun vendorPreflight(): Boolean = try {
        val pm = packageManager
        val p = pm.getPermissionInfo(PermissionProbe.PERMISSION,0)
        val s = pm.getServiceInfo(daemon,0)
        val appEnabled = when (pm.getApplicationEnabledSetting(s.packageName)) {
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> s.applicationInfo.enabled
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            else -> false
        }
        val componentEnabled = when (pm.getComponentEnabledSetting(daemon)) {
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> s.enabled
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            else -> false
        }
        val matches = pm.queryIntentServices(Intent(PermissionProbe.ACTION).setPackage(ZlinkProbe.PACKAGE),0)
        val exact = matches.size == 1 && matches[0].serviceInfo?.name == daemon.className &&
            matches[0].serviceInfo?.packageName == daemon.packageName &&
            s.permission == PermissionProbe.PERMISSION
        BinderProbeRules.vendorEligible(true,p.packageName == ZlinkProbe.PACKAGE,p.protectionLevel == 0,
            pm.checkPermission(PermissionProbe.PERMISSION,packageName) == PackageManager.PERMISSION_GRANTED,
            exact,appEnabled && componentEnabled,s.exported)
    } catch (_: Exception) { false }

    private fun startProbe(intent: Intent, flags: Int, source: String, vendor: Boolean) {
        if (attempted || active != null) return
        attempted = true
        val run = ++generation
        status.text = "$source | CONNECTING"
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                if (run != generation || active !== this) return
                if (vendor && name != daemon) { finishProbe("WRONG_COMPONENT",run); return }
                // The standard descriptor call is synchronous; never block the UI.
                Thread {
                    val result = try {
                        "$source | CONNECTED\ndescriptor=" + BinderProbeRules.safeDescriptor(binder.interfaceDescriptor)
                    } catch (_: SecurityException) { "$source | DESCRIPTOR_DENIED" }
                      catch (_: Exception) { "$source | DESCRIPTOR_ERROR" }
                    main.post { finishProbe(result,run) }
                }.apply { isDaemon = true; start() }
            }
            override fun onServiceDisconnected(name: ComponentName) { finishProbe("$source | DISCONNECTED",run) }
            override fun onBindingDied(name: ComponentName) { finishProbe("$source | BINDING_DIED",run) }
            override fun onNullBinding(name: ComponentName) { finishProbe("$source | NULL_BINDING",run) }
        }
        active = connection
        val deadline = Runnable { finishProbe("$source | TIMEOUT",run) }
        timeout = deadline
        main.postDelayed(deadline,BinderProbeRules.TIMEOUT_MS)
        try {
            if (!bindService(intent,connection,flags)) finishProbe("$source | BIND_RETURNED_FALSE",run)
        } catch (_: SecurityException) { finishProbe("$source | ACCESS_DENIED",run) }
          catch (_: Exception) { finishProbe("$source | BIND_ERROR",run) }
    }

    private fun finishProbe(result: String, run: Int) {
        if (run != generation || active == null) return
        generation++
        timeout?.let { main.removeCallbacks(it) }
        timeout = null
        val connection = active
        active = null
        val release = try { if (connection != null) unbindService(connection); "UNBOUND" }
            catch (_: IllegalArgumentException) { "NOT_REGISTERED" }
            catch (_: Exception) { "UNBIND_ERROR" }
        status.text = "$result\n$release\nNo metadata | No vendor methods | CAN disabled"
    }
    override fun onStop() {
        finishProbe("ACTIVITY_STOPPED",generation)
        super.onStop()
    }
    override fun onDestroy() {
        finishProbe("ACTIVITY_DESTROYED",generation)
        super.onDestroy()
    }
}
