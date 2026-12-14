package io.github.covershift.audioem

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.util.Locale

class FisStatusActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var status: TextView
    private lateinit var fis: TextView
    private lateinit var trace: TextView
    private lateinit var start: Button
    private lateinit var stop: Button
    private var chosen: ApplicationInfo? = null
    private val tick = object : Runnable {
        override fun run() { render(); handler.postDelayed(this, 500L) }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 16, 24, 16) }
        setContentView(ScrollView(this).apply { addView(panel) })
        fun label(value: String, size: Float = 18f): TextView = TextView(this).apply {
            text = value; textSize = size; setPadding(0, 8, 0, 8); panel.addView(this)
        }
        fun button(value: String, action: () -> Unit): Button = Button(this).apply {
            text = value; setOnClickListener { action() }; panel.addView(this)
        }
        label("AUDI FIS · ESTADO CARPLAY · 0.2.0", 23f)
        label("Estacionado: inicia la prueba, desconecta CarPlay, conéctalo de nuevo y regresa aquí. Sin root, sin ADB y sin escribir CAN.")
        status = label("")
        label("Texto previsto en FIS (NO ENVIADO)", 15f)
        fis = label("", 28f).apply {
            setBackgroundColor(Color.BLACK); setTextColor(Color.RED); typeface = Typeface.MONOSPACE
            setPadding(16, 16, 16, 16)
        }
        trace = label("", 15f)
        start = button("INICIAR PRUEBA DE CONEXIÓN (180 s)") {
            try { startForegroundService(Intent(this, FisStatusService::class.java)) }
            catch (_: Exception) { Toast.makeText(this,"No se pudo iniciar",Toast.LENGTH_LONG).show() }
        }
        stop = button("DETENER") { stopService(Intent(this, FisStatusService::class.java)) }
        button("EXPORTAR APK DEL CANBUS QF (SOLO ARCHIVO)") { chooseCanPackage() }
        label("El estado de la propiedad es candidato, no una confirmación del enlace hasta verificar sus cambios. El cuadro físico todavía no recibe el texto. Exportar CANBUS permite analizar la interfaz Raise; solo copia el APK instalado, nunca datos privados o firmware.")
        render()
    }
    private fun render() {
        val s = FisConnectionState.snapshot()
        val observed = when (s.estimate) {
            FisConnectionEstimate.CONNECTED_EVENT -> "Connected: CarPlay (evento)"
            FisConnectionEstimate.DISCONNECTED_EVENT -> "Not connected (evento)"
            FisConnectionEstimate.CANDIDATE_CONNECTED -> "Connected: CarPlay (candidato)"
            FisConnectionEstimate.CANDIDATE_DISCONNECTED -> "Not connected (candidato)"
            FisConnectionEstimate.UNKNOWN -> "Estado no confirmado"
        }
        status.text = s.note + "\n" + observed + "\nzj.phonelink.type: " + s.property +
            "\nBroadcast: " + s.signal + " / " + s.mode + "\nCambios de propiedad: " + s.propertyChanges +
            " | Eventos: " + s.broadcasts
        fis.text = when (s.estimate) {
            FisConnectionEstimate.CONNECTED_EVENT, FisConnectionEstimate.CANDIDATE_CONNECTED -> "CARPLAY\nCONNECTD"
            FisConnectionEstimate.DISCONNECTED_EVENT, FisConnectionEstimate.CANDIDATE_DISCONNECTED -> "CARPLAY\nNOT CONN"
            else -> "CARPLAY\nUNKNOWN"
        }
        trace.text = s.transitions.joinToString("\n")
        start.isEnabled = !s.active
        stop.isEnabled = s.active
    }

    /** Browse only vendor system APKs matching CAN/framework, not user applications or data. */
    private fun chooseCanPackage() {
        try {
            val candidates = packageManager.getInstalledApplications(0).filter { app ->
                val pkg = app.packageName.lowercase(Locale.ROOT)
                val apk = File(app.sourceDir).name.lowercase(Locale.ROOT)
                val isSystem = app.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                isSystem && pkg.startsWith("com.qf.") &&
                    (pkg == "com.qf.framework" || pkg.contains("canbus") || pkg.contains("vehicle") ||
                    pkg.contains("carapp") || apk.contains("canbus") || apk.contains("framework"))
            }.sortedBy { it.packageName }.take(12)
            if (candidates.isEmpty()) {
                Toast.makeText(this,"No se encontró el APK de CANBUS QF",Toast.LENGTH_LONG).show()
                return
            }
            val labels = candidates.map { it.loadLabel(packageManager).toString() + "\n" + it.packageName + " / " + File(it.sourceDir).name }.toTypedArray()
            AlertDialog.Builder(this).setTitle("Selecciona el APK de CANBUS (o QF Framework)")
                .setItems(labels) { _, i ->
                    chosen = candidates[i]
                    val name = File(candidates[i].sourceDir).name
                    startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "application/vnd.android.package-archive"
                        putExtra(Intent.EXTRA_TITLE, if (name == "base.apk") candidates[i].packageName + ".apk" else name)
                    }, 721)
                }.setNegativeButton("Cancelar",null).show()
        } catch (_: Exception) {
            Toast.makeText(this,"Android no permitió listar el paquete",Toast.LENGTH_LONG).show()
        }
    }
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if (requestCode != 721 || resultCode != RESULT_OK) { chosen = null; return }
        val app = chosen ?: return
        chosen = null
        val uri = data?.data ?: return
        Toast.makeText(this,"Copiando el APK del sistema…",Toast.LENGTH_SHORT).show()
        Thread {
            val ok = try {
                val file = File(app.sourceDir)
                if (!file.isFile || file.length() !in 1..(100L*1024L*1024L)) false
                else contentResolver.openOutputStream(uri,"w")?.use { out ->
                    file.inputStream().use { input ->
                        input.copyTo(out) == file.length()
                    }
                } ?: false
            } catch (_: Exception) { false }
            runOnUiThread { Toast.makeText(this, if (ok) "APK exportado; puedes compartirlo manualmente" else "No se pudo leer o exportar el APK", Toast.LENGTH_LONG).show() }
        }.start()
    }
    override fun onResume() { super.onResume(); handler.removeCallbacks(tick); handler.post(tick) }
    override fun onPause() { handler.removeCallbacks(tick); super.onPause() }
}
