package io.github.covershift.audioem

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.ViewGroup
import android.widget.*
import androidx.work.*
import java.util.concurrent.TimeUnit

class MainActivity: Activity() {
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
        label("Audi OEM Integration — Diagnóstico 0.1")
        label("Solo lectura. CAN deshabilitado. No se capturan títulos ni notificaciones.")
        status = label("")
        queue = label("Envío: sin reporte")
        button("Autorizar acceso multimedia") { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        button("Iniciar registro") {
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),3)
            startForegroundService(Intent(this,Recorder::class.java))
            status.text="Registro solicitado; puedes abrir CarPlay"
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
        refresh()
    }
    // Activity uses explicit refresh rather than a lifecycle dependency.
    private fun refresh() {
        status.text="Android SDK "+Build.VERSION.SDK_INT+" | Eventos: "+ReportStore.count(this)
        val wm=WorkManager.getInstance(this)
        wm.getWorkInfosForUniqueWork("upload").apply {
            addListener({
                try {
                    val state=get().firstOrNull()?.state
                    queue.text="Envío: "+when(state) {
                        WorkInfo.State.ENQUEUED,WorkInfo.State.BLOCKED -> "Pendiente de conexión o reintento"
                        WorkInfo.State.RUNNING -> "Enviando"
                        WorkInfo.State.SUCCEEDED -> "Enviado"
                        WorkInfo.State.FAILED -> "Error"
                        WorkInfo.State.CANCELLED -> "Cancelado"
                        else -> "Sin reporte"
                    }
                } catch (_:Exception) { queue.text="Envío: estado no disponible" }
            },mainExecutorCompat())
        }
    }
    private fun mainExecutorCompat() = java.util.concurrent.Executor { runOnUiThread(it) }
    override fun onResume() { super.onResume(); if (::status.isInitialized) refresh() }
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode==7 && resultCode==RESULT_OK) data?.data?.let { uri ->
            try { contentResolver.openOutputStream(uri)?.use { it.write(exportText.toByteArray(Charsets.UTF_8)) } }
            catch (_:Exception) { Toast.makeText(this,"No se pudo exportar",Toast.LENGTH_LONG).show() }
        }
    }
}
