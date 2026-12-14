package io.github.covershift.audioem

import android.Manifest
import androidx.activity.ComponentActivity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.*
import androidx.work.*
import java.util.concurrent.TimeUnit

class MainActivity: ComponentActivity() {
    private lateinit var status: TextView
    private lateinit var queue: TextView
    private var exportText = ""
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24,16,24,16) }
        val scroll = ScrollView(this).apply { addView(layout) }
        setContentView(scroll)
        fun label(s: String) = TextView(this).apply { text=s; textSize=18f; layout.addView(this) }
        fun button(s: String, f: () -> Unit) { layout.addView(Button(this).apply { text=s; setOnClickListener { f() } }) }
        label("Audi OEM Integration — Diagnóstico ZLINK 0.1.7-dev")
        label("Solo lectura. CAN deshabilitado. ZLINK / CarPlay; no se guardan títulos, artistas ni notificaciones.")
        status = label("")
        queue = label("Envío: sin reporte")
        button("PROBAR ZLINK: TÍTULO Y ARTISTA (REAL)") {
            startActivity(Intent(this, ZlinkLogcatActivity::class.java))
        }
        button("Simular CarPlay / FIS (sin CAN)") {
            CarPlayPreview.show(this)
        }
        button("Resumen ZLINK (sin IPC)") {
            android.app.AlertDialog.Builder(this).setTitle("Resumen local — sin conexión Binder")
                .setMessage(PermissionProbe.summary(this))
                .setPositiveButton("Cerrar",null).show()
        }
        button("Comprobar permiso ZLINK / servicios") {
            val report = PermissionProbe.inspect(this)
            val content = TextView(this).apply {
                text = report
                textSize = 17f
                setTextIsSelectable(true)
                setPadding(24,16,24,16)
            }
            val pane = ScrollView(this).apply { addView(content) }
            android.app.AlertDialog.Builder(this).setTitle("Permisos e interfaces — solo lectura")
                .setView(pane)
                .setPositiveButton("Cerrar",null)
                .setNeutralButton("Exportar TXT") { _,_ ->
                    exportText = report
                    startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE); type="text/plain"
                        putExtra(Intent.EXTRA_TITLE,"zlink-permission.txt")
                    },7)
                }.show()
        }
        button("Inspeccionar ZLINK / QF (solo lectura)") {
            val report = InterfaceInspector.inspect(this)
            val content = TextView(this).apply {
                text = report
                textSize = 15f
                setTextIsSelectable(true)
                setPadding(24,16,24,16)
            }
            val pane = ScrollView(this).apply { addView(content) }
            android.app.AlertDialog.Builder(this).setTitle("Interfaces locales — no se envían")
                .setView(pane)
                .setPositiveButton("Cerrar",null)
                .setNeutralButton("Exportar TXT") { _,_ ->
                    exportText = report
                    startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE); type="text/plain"
                        putExtra(Intent.EXTRA_TITLE,"zlink-interfaces.txt")
                    },7)
                }.show()
        }
        button("Autorizar acceso multimedia") {
            try { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
            catch (_: Exception) { Toast.makeText(this,"La radio no ofrece este ajuste",Toast.LENGTH_LONG).show() }
        }
        button("Iniciar registro") {
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),3)
            try {
                startForegroundService(Intent(this,Recorder::class.java))
                status.text="Registro solicitado; puedes abrir CarPlay"
            } catch (_: Exception) { status.text="Android no permitió iniciar el registro" }
        }
        button("Detener registro") { stopService(Intent(this,Recorder::class.java)); refresh() }
        button("Ver reporte") {
            android.app.AlertDialog.Builder(this).setTitle("Datos técnicos a enviar")
                .setMessage(ReportStore.snapshot(this).toString(2)).setPositiveButton("Cerrar",null).show()
        }
        button("Enviar log") {
            if (ReceiverConfig.endpoint(this).isBlank()) {
                Toast.makeText(this,"Configura el receptor una sola vez",Toast.LENGTH_LONG).show()
            } else {
                val payload=ReportStore.snapshot(this).toString()
                if (payload.toByteArray(Charsets.UTF_8).size > 8000) {
                    Toast.makeText(this,"Reporte demasiado grande; exporta o reinicia el registro",Toast.LENGTH_LONG).show()
                    return@button
                }
                val request=OneTimeWorkRequestBuilder<UploadWorker>()
                    .setInputData(workDataOf("payload" to payload))
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL,30,TimeUnit.SECONDS).build()
                WorkManager.getInstance(this).enqueueUniqueWork("upload",ExistingWorkPolicy.KEEP,request)
            }
        }
        button("Cancelar envío") { WorkManager.getInstance(this).cancelUniqueWork("upload") }
        button("Exportar TXT") {
            exportText=ReportStore.snapshot(this).toString(2)
            startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type="text/plain"; putExtra(Intent.EXTRA_TITLE,"audi-diagnostic.txt")
            },7)
        }
        button("Borrar registro") { stopService(Intent(this,Recorder::class.java)); ReportStore.reset(this); refresh() }
        label("Configuración inicial del receptor")
        val url=EditText(this).apply { hint="https://…/report"; setSingleLine(); setText(ReceiverConfig.endpoint(this@MainActivity)); layout.addView(this) }
        val token=EditText(this).apply { hint="Clave de envío"; inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD; layout.addView(this) }
        button("Guardar receptor") {
            try { ReceiverConfig.save(this,url.text.toString(),token.text.toString()); token.text.clear(); Toast.makeText(this,"Guardado",Toast.LENGTH_SHORT).show() }
            catch (_:Exception) { Toast.makeText(this,"Configuración inválida o no disponible",Toast.LENGTH_LONG).show() }
        }
        button("Actualizar estado") { refresh() }
        WorkManager.getInstance(this).getWorkInfosForUniqueWorkLiveData("upload").observe(this) { infos ->
            val state = infos.firstOrNull { !it.state.isFinished }?.state ?: infos.lastOrNull()?.state
            queue.text="Envío: "+when(state) {
                WorkInfo.State.ENQUEUED,WorkInfo.State.BLOCKED -> "Pendiente de conexión o reintento"
                WorkInfo.State.RUNNING -> "Enviando"
                WorkInfo.State.SUCCEEDED -> "Enviado"
                WorkInfo.State.FAILED -> "Error"
                WorkInfo.State.CANCELLED -> "Cancelado"
                else -> "Sin reporte"
            }
        }
        refresh()
    }
    private fun refresh() {
        status.text="Android SDK "+Build.VERSION.SDK_INT+" | Eventos: "+ReportStore.count(this)
    }
    override fun onResume() { super.onResume(); if (::status.isInitialized) refresh() }
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode==7 && resultCode==RESULT_OK) data?.data?.let { uri ->
            try { contentResolver.openOutputStream(uri)?.use { it.write(exportText.toByteArray(Charsets.UTF_8)) } }
            catch (_:Exception) { Toast.makeText(this,"No se pudo exportar",Toast.LENGTH_LONG).show() }
        }
    }
}
