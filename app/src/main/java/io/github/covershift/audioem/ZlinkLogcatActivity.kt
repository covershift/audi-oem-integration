package io.github.covershift.audioem

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class ZlinkLogcatActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var state: TextView
    private lateinit var track: TextView
    private lateinit var start: Button
    private lateinit var stop: Button
    private lateinit var clear: Button
    private val tick = object : Runnable {
        override fun run() {
            render()
            handler.postDelayed(this, 500L)
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 16, 24, 16)
        }
        setContentView(ScrollView(this).apply { addView(panel) })
        fun label(value: String, size: Float = 18f): TextView = TextView(this).apply {
            text = value; textSize = size; setPadding(0, 8, 0, 8); panel.addView(this)
        }
        fun button(value: String, f: () -> Unit): Button = Button(this).apply {
            text = value; setOnClickListener { f() }; panel.addView(this)
        }
        label("ZLINK · METADATOS ROOT · 0.1.8", 23f)
        label("Solo lectura ROOT. Estacionado: inicia la prueba, acepta la solicitud de superusuario si aparece, abre CarPlay y cambia 2–3 canciones. Regresa aquí después de reproducirlas.")
        state = label("")
        track = label("", 21f).apply {
            setBackgroundColor(Color.rgb(20, 20, 20))
            setTextColor(Color.WHITE)
            setPadding(20, 16, 20, 16)
        }
        start = button("INICIAR PRUEBA ROOT (120 s)") {
            if (ZlinkLogState.snapshot().phase != ZlinkLogPhase.ACTIVE) {
                try {
                    startForegroundService(Intent(this, ZlinkLogcatService::class.java))
                    state.text = "Iniciando prueba…"
                } catch (_: Exception) {
                    state.text = "Android impidió iniciar el servicio."
                }
            }
        }
        stop = button("DETENER PRUEBA") { stopService(Intent(this, ZlinkLogcatService::class.java)) }
        clear = button("BORRAR RESULTADO LOCAL") { ZlinkLogState.clear(); render() }
        label("ROOT solo para leer btopt y el archivo de ZLINK si existe. No cambia permisos, propiedades, servicios ni CAN. No guarda ni envía títulos. Pulsa detener si quieres finalizar.")
        button("VOLVER") { finish() }
        render()
    }
    private fun render() {
        val s = ZlinkLogState.snapshot()
        val granted = s.granted ?: (checkSelfPermission(Manifest.permission.READ_LOGS) == PackageManager.PERMISSION_GRANTED)
        val running = s.phase == ZlinkLogPhase.ACTIVE
        val phase = when (s.phase) {
            ZlinkLogPhase.IDLE -> "Lista para iniciar"
            ZlinkLogPhase.ACTIVE -> "Capturando en segundo plano"
            ZlinkLogPhase.TIMEOUT -> "Prueba terminada"
            ZlinkLogPhase.STOPPED -> "Prueba detenida"
            ZlinkLogPhase.ENDED -> "Logcat terminó"
            ZlinkLogPhase.ERROR -> "Android no permitió continuar o Logcat falló"
        }
        val conclusion = when {
            s.title != null && s.artist != null -> "Título y artista observados en registros ZLINK"
            s.fieldEvents > 0 -> "Se detectaron campos; resultado parcial"
            s.tagEvents > 0 -> "Etiqueta btopt visible, sin atributos de canción aún"
            s.root == ZlinkRootStatus.DENIED -> "Superusuario no concedido o su rechazado"
            s.root == ZlinkRootStatus.UNAVAILABLE -> "No se pudo ejecutar su"
            s.root == ZlinkRootStatus.PENDING && running -> "Esperando autorización de superusuario"
            s.phase == ZlinkLogPhase.IDLE -> "Sin prueba"
            running -> "Esperando cambios de pista"
            s.root != ZlinkRootStatus.GRANTED -> "Sin datos; root no confirmado"
            else -> "Sin datos; los logs pueden estar deshabilitados"
        }
        val root = when (s.root) {
            ZlinkRootStatus.PENDING -> "PENDIENTE"
            ZlinkRootStatus.GRANTED -> "CONCEDIDO (UID 0)"
            ZlinkRootStatus.DENIED -> "NO CONCEDIDO"
            ZlinkRootStatus.UNAVAILABLE -> "SU NO DISPONIBLE"
        }
        val property = when (s.closedLog) { "TRUE" -> "TRUE (cerrado)"; "FALSE" -> "FALSE"; "UNSET" -> "NO DEFINIDO"; else -> "DESCONOCIDO" }
        val file = when (s.fileStatus) { "FOUND" -> "ENCONTRADO"; "ABSENT" -> "NO ENCONTRADO"; else -> "PENDIENTE" }
        state.text = "$phase\nROOT: $root | READ_LOGS normal: ${if (granted) "SÍ" else "NO"}\n" +
            "Logcat btopt: ${s.tagEvents} | Archivo: $file (${s.fileEvents} campos)\n" +
            "persist.zj.closelog: $property | Campos totales: ${s.fieldEvents}\n$conclusion"
        track.text = "ÚLTIMOS CAMPOS OBSERVADOS (no historial)\n\n" +
            "Título: ${s.title ?: "—"}\nArtista: ${s.artist ?: "—"}\nÁlbum: ${s.album ?: "—"}"
        start.isEnabled = !running
        stop.isEnabled = running
        clear.isEnabled = !running
    }
    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(tick)
        handler.post(tick)
    }
    override fun onPause() {
        handler.removeCallbacks(tick)
        super.onPause()
    }
}
