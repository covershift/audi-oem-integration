package io.github.covershift.audioem

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.io.OutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

internal object FirmwarePackagePolicy {
    val known = listOf("com.qf.appstore", "com.qf.upgrade", "com.qf.update",
        "com.qf.systemupdate", "com.qf.ota", "com.qf.deviceserviceNew", "com.qf.deviceservice")
    private val words = Regex("update|upgrade|appstore|firmware|canbox|fota|(^|[._ -])ota([._ -]|$)")
    fun accepts(pkg: String, label: String, apkName: String, system: Boolean): Boolean {
        if (known.any { it.equals(pkg, ignoreCase = true) }) return true
        if (!system || pkg.startsWith("com.google.") || pkg == "com.android.vending") return false
        return words.containsMatchIn("$pkg $label $apkName".lowercase(Locale.ROOT)) ||
            (pkg.startsWith("com.qf.", true) && pkg.contains("deviceservice", true))
    }
}

/** Owner-selected system updater export. No vendor execution, private data, CAN IPC or network. */
class FirmwareExportActivity : Activity() {
    private val limit = 256L * 1024 * 1024
    private lateinit var result: TextView
    private lateinit var export: Button
    private lateinit var report: Button
    private lateinit var scan: Button
    private var pendingPackage: String? = null
    private var pendingZip = false
    private var writing = false
    private data class Candidate(val pkg: String, val label: String, val version: String)
    private var candidates = emptyList<Candidate>()
    private var inventory = ""

    private fun system(app: ApplicationInfo) =
        app.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
    private fun appLabel(app: ApplicationInfo): String = try {
        app.loadLabel(packageManager).toString().replace('\n',' ').take(100)
    } catch (_: Exception) { app.packageName }

    @Suppress("DEPRECATION")
    private fun updaterFiles(pkg: String): List<File> {
        val info = packageManager.getPackageInfo(pkg, 0)
        val app = info.applicationInfo ?: error("Sin información")
        check(FirmwarePackagePolicy.accepts(app.packageName, appLabel(app), File(app.sourceDir).name, system(app)))
        val paths = listOf(app.sourceDir) + (app.splitSourceDirs?.toList() ?: emptyList())
        check(paths.size in 1..32)
        val files = paths.map { File(it) }
        check(files.all { it.isFile && it.canRead() && it.length() in 1..limit })
        check(files.sumOf { it.length() } <= limit)
        return files
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingPackage = savedInstanceState?.getString("pkg")
        pendingZip = savedInstanceState?.getBoolean("zip") ?: false
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 16, 24, 12)
        }
        setContentView(ScrollView(this).apply { addView(body) })
        fun text(value: String, size: Float = 18f) = TextView(this).apply {
            text = value
            textSize = size
            setPadding(0, 6, 0, 6)
            body.addView(this)
        }
        fun button(value: String, onClick: () -> Unit) = Button(this).apply {
            text = value
            setOnClickListener { onClick() }
            body.addView(this)
        }
        text("AUDI FIS · ACTUALIZADOR QF · 0.2.2", 23f)
        text("Solo identifica y copia APK de actualizadores. No ejecuta ni instala actualizaciones, no escribe CAN.")
        scan = button("BUSCAR DE NUEVO") { refresh() }
        export = button("ELEGIR APK PARA EXPORTAR") { chooseCandidate() }
        report = button("EXPORTAR INVENTARIO TXT") { chooseReport() }
        result = text("Buscando…", 17f)
        refresh()
    }

    @Suppress("DEPRECATION")
    private fun refresh() {
        if (writing) return
        try {
            val apps = packageManager.getInstalledApplications(0).filter {
                system(it) || FirmwarePackagePolicy.known.any { k -> k.equals(it.packageName, true) }
            }.associateBy { it.packageName }.toMutableMap()
            FirmwarePackagePolicy.known.forEach { pkg ->
                try { apps[pkg] = packageManager.getApplicationInfo(pkg, 0) } catch (_: Exception) {}
            }
            candidates = apps.values.filter {
                FirmwarePackagePolicy.accepts(it.packageName, appLabel(it), File(it.sourceDir).name, system(it))
            }.map { a ->
                val version = try { packageManager.getPackageInfo(a.packageName, 0).versionName ?: "?" }
                    catch (_: Exception) { "?" }
                Candidate(a.packageName, appLabel(a), version)
            }.distinctBy { it.pkg }.sortedWith(compareBy<Candidate> {
                if (it.pkg.startsWith("com.qf.", true)) 0 else 1
            }.thenBy { it.pkg })
            val vendor = apps.values.filter { it.packageName.startsWith("com.qf.", true) }
                .map { it.packageName }.distinct().sorted()
            val lines = candidates.map { it.label + " · " + it.pkg + " · " + it.version }
            inventory = "SDK Android: " + Build.VERSION.SDK_INT +
                "\nCandidatos: " + candidates.size + "\n" + lines.joinToString("\n") +
                "\n\nPaquetes QF visibles:\n" + vendor.joinToString("\n")
            result.text = if (candidates.isEmpty())
                "No se encontró un actualizador. Exporta el INVENTARIO TXT para comprobar los módulos QF visibles.\n\n" + inventory
            else "Selecciona ELEGIR APK PARA EXPORTAR.\n\n" + inventory
        } catch (_: Exception) {
            candidates = emptyList()
            inventory = "Android SDK " + Build.VERSION.SDK_INT + "\nNo se pudo consultar PackageManager."
            result.text = inventory
        }
    }

    private fun chooseCandidate() {
        if (writing) return
        if (candidates.isEmpty()) {
            AlertDialog.Builder(this).setMessage("No hay un APK de actualizador disponible. Puedes exportar el inventario TXT.")
                .setPositiveButton("Exportar inventario") { _, _ -> chooseReport() }
                .setNegativeButton("Cerrar", null).show()
            return
        }
        val list = candidates
        AlertDialog.Builder(this).setTitle("Selecciona un actualizador")
            .setItems(list.map { it.label + "\n" + it.pkg + " · " + it.version }.toTypedArray()) { _, i ->
                chooseDestination(list[i].pkg)
            }.setNegativeButton("Cancelar", null).show()
    }

    @Suppress("DEPRECATION")
    private fun chooseDestination(pkg: String) {
        try {
            val files = updaterFiles(pkg)
            pendingZip = files.size > 1
            pendingPackage = pkg
            startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = if (pendingZip) "application/zip" else "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_TITLE, pkg + if (pendingZip) "_APKs.zip" else ".apk")
            }, 735)
        } catch (_: Exception) {
            result.text = "No se pudo leer ese APK, o supera el límite de tamaño.\n\n" + inventory
        }
    }

    @Suppress("DEPRECATION")
    private fun chooseReport() {
        if (writing) return
        try {
            startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "text/plain"
                putExtra(Intent.EXTRA_TITLE, "QF_Updater_Inventory.txt")
            }, 736)
        } catch (_: Exception) {
            result.text = "No se pudo abrir el selector de archivos.\n\n" + inventory
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("zip", pendingZip)
        outState.putString("pkg", pendingPackage)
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
        if (requestCode !in listOf(735,736) || resultCode != RESULT_OK || writing) return
        val uri = data?.data ?: return
        val pkg = pendingPackage
        val archive = pendingZip
        val snapshot = inventory
        writing = true
        listOf(scan,export,report).forEach { it.isEnabled = false }
        result.text = "Copiando…"
        Thread {
            val ok = try {
                if (requestCode == 736) {
                    contentResolver.openOutputStream(uri, "w")?.use { it.write(snapshot.toByteArray(Charsets.UTF_8)) }
                        ?: error("Sin destino")
                } else {
                    val files = updaterFiles(pkg ?: error("Sin paquete"))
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
                    } else stream.use { copy(files.single(), it) }
                }
                true
            } catch (_: Exception) { false }
            runOnUiThread {
                if (!isDestroyed) {
                    writing = false
                    listOf(scan,export,report).forEach { it.isEnabled = true }
                    result.text = (if (ok) "EXPORTADO CORRECTAMENTE. Comparte el archivo en Drive."
                        else "Exportación fallida. No compartas un archivo incompleto.") + "\n\n" + inventory
                }
            }
        }.start()
    }
}
