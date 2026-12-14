package io.github.covershift.audioem

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Exact-package exporter; no execution of the updater, private data, CAN IPC or network. */
class FirmwareExportActivity : Activity() {
    private val targetPackage = "com.qf.appstore"
    private val limit = 256L * 1024 * 1024
    private lateinit var result: TextView
    private lateinit var export: Button
    private var pendingZip = false

    @Suppress("DEPRECATION")
    private fun updaterFiles(): Pair<String, List<File>> {
        val info = packageManager.getPackageInfo(targetPackage, 0)
        val app = info.applicationInfo ?: throw IllegalStateException("Sin información")
        check(app.packageName == targetPackage)
        val paths = listOf(app.sourceDir) + (app.splitSourceDirs?.toList() ?: emptyList())
        check(paths.size in 1..32)
        val files = paths.map { File(it) }
        check(files.all { it.isFile && it.canRead() && it.length() in 1..limit })
        check(files.sumOf { it.length() } <= limit)
        return (info.versionName ?: "sin versión") to files
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingZip = savedInstanceState?.getBoolean("zip") ?: false
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 20, 24, 20)
        }
        setContentView(ScrollView(this).apply { addView(body) })
        fun text(value: String, size: Float = 18f) = TextView(this).apply {
            text = value
            textSize = size
            setPadding(0, 8, 0, 8)
            body.addView(this)
        }
        text("AUDI FIS · FIRMWARE · 0.2.1", 25f)
        text("Solo extrae la aplicación de actualizaciones QF instalada. No la ejecuta, no descarga ni instala firmware, no modifica codificación y no escribe CAN. Estacionado.")
        result = text("Buscando com.qf.appstore…")
        export = Button(this).apply {
            text = "EXPORTAR QF APPSTORE"
            setOnClickListener { chooseDestination() }
            body.addView(this)
        }
        text("Después comparte el archivo QF_AppStore en Drive de forma manual. No incluye datos de la aplicación ni logs.")
        refresh()
    }

    private fun refresh() {
        try {
            val (version, files) = updaterFiles()
            result.text = "QF AppStore encontrado\nPaquete: " + targetPackage +
                "\nVersión: " + version + "\nArchivos APK: " + files.size
            export.isEnabled = true
        } catch (_: PackageManager.NameNotFoundException) {
            result.text = "QF AppStore no encontrado o no visible."
            export.isEnabled = false
        } catch (_: Exception) {
            result.text = "No se pudo leer el APK instalado o supera el límite de tamaño."
            export.isEnabled = false
        }
    }

    @Suppress("DEPRECATION")
    private fun chooseDestination() {
        try {
            val (_, files) = updaterFiles()
            pendingZip = files.size > 1
            startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = if (pendingZip) "application/zip" else "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_TITLE, if (pendingZip) "QF_AppStore_APKs.zip" else "QF_AppStore.apk")
            }, 735)
        } catch (_: Exception) {
            result.text = "No se pudo abrir el selector de archivos."
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("zip", pendingZip)
        super.onSaveInstanceState(outState)
    }

    private fun copy(file: File, output: OutputStream) {
        val before = file.length()
        check(before in 1..limit)
        val count = file.inputStream().use { it.copyTo(output) }
        check(count == before && file.length() == before)
    }

    @Deprecated("Uses the platform document picker for compatibility with Android 10.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 735 || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val archive = pendingZip
        export.isEnabled = false
        result.text = "Copiando el APK; espera…"
        Thread {
            val ok = try {
                val (_, files) = updaterFiles()
                check(archive == (files.size > 1))
                val stream = contentResolver.openOutputStream(uri, "w") ?: error("Sin destino")
                if (archive) {
                    ZipOutputStream(stream).use { zip ->
                        files.forEachIndexed { i, file ->
                            zip.putNextEntry(ZipEntry(if (i == 0) "base.apk" else "split_$i.apk"))
                            copy(file, zip)
                            zip.closeEntry()
                        }
                    }
                } else {
                    stream.use { copy(files.single(), it) }
                }
                true
            } catch (_: Exception) { false }
            runOnUiThread {
                if (!isDestroyed) {
                    result.text = if (ok) "EXPORTADO CORRECTAMENTE. Comparte QF_AppStore en Drive."
                        else "Exportación fallida. El archivo puede estar incompleto; no lo compartas."
                    export.isEnabled = true
                }
            }
        }.start()
    }
}
