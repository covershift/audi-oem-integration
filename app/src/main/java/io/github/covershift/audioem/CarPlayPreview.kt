package io.github.covershift.audioem

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.SystemClock
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Button

// Manual in-memory simulation only. No persistence, vendor IPC, sockets or CAN.
internal object CarPlayPreview {
    fun show(context: Context) {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24,16,24,16)
        }
        root.addView(TextView(context).apply {
            text = "SIMULACIÓN LOCAL — no es el FIS real. Dos líneas de 8 caracteres provisionales."
        })
        val screen = TextView(context).apply {
            setBackgroundColor(Color.BLACK)
            setTextColor(Color.RED)
            typeface = Typeface.MONOSPACE
            textSize = 28f
            setPadding(24,16,24,16)
        }
        root.addView(screen)
        val formatter = CarPlayFormatter()
        val demo = CarPlayTrack("Noche de prueba", "Artista ficticio")
        fun display(mode: CarPlayMode, track: CarPlayTrack? = null, stale: Boolean = false,
                    available: Boolean = true, warning: Boolean = false) {
            val now = SystemClock.elapsedRealtime()
            val source = CarPlaySource { CarPlaySample(mode, track, if (stale) -1 else now) }
            screen.text = when (val result = formatter.render(source.snapshot(), now, available, warning)) {
                is FisPreview.Text -> result.value.top + "\n" + result.value.bottom
                FisPreview.Yield -> "AVISO OEM\nPrioridad"
                FisPreview.Unavailable -> "SIN TRANSPORTE"
            }
        }
        fun button(label: String, action: () -> Unit) {
            root.addView(Button(context).apply { text = label; setOnClickListener { action() } })
        }
        button("Reproducir") { display(CarPlayMode.PLAYING, demo) }
        button("Cambiar canción") { display(CarPlayMode.PLAYING, CarPlayTrack("Otra pista", "Grupo demo")) }
        button("Pausar") { display(CarPlayMode.PAUSED, demo) }
        button("Desconectar") { display(CarPlayMode.DISCONNECTED) }
        button("Datos vencidos") { display(CarPlayMode.PLAYING, demo, stale = true) }
        button("Aviso OEM") { display(CarPlayMode.PLAYING, demo, warning = true) }
        button("Transporte no disponible") { display(CarPlayMode.PLAYING, demo, available = false) }
        display(CarPlayMode.IDLE)
        AlertDialog.Builder(context).setTitle("CarPlay / FIS — simulador")
            .setView(android.widget.ScrollView(context).apply { addView(root) })
            .setPositiveButton("Cerrar", null).show()
    }
}
