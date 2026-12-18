package io.github.covershift.audioem

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class NativePlaybackActivity : Activity() {
    companion object { private val sampleLock = Any() }

    private val player = "com.qf.musicplayer"
    private val tracks = listOf("01 - CARPLAY ON.wav", "02 - CARPLAY OFF.wav")
    private val trackStore by lazy { getSharedPreferences("createdSilence", MODE_PRIVATE) }
    private lateinit var notice: TextView
    private val controls = mutableListOf<Button>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 16, 24, 16)
        }
        setContentView(ScrollView(this).apply { addView(layout) })

        fun label(value: String, size: Float = 18f) = TextView(this).apply {
            text = value
            textSize = size
            setPadding(0, 8, 0, 8)
            layout.addView(this)
        }

        label("Audi FIS · Reproducción QF · 0.3.0", 23f)
        label("Con el auto estacionado, inicia una pista silenciosa en Música QF y observa el FIS físico. Busca USB, CD, TRACK o un número de pista.")
        label("Son muestras de 30 segundos para activar la fuente de música local. Música QF puede tomar el audio durante la prueba.")
        tracks.forEachIndexed { index, _ ->
            controls += Button(this).apply {
                text = "REPRODUCIR PISTA " + (index + 1)
                setOnClickListener { play(index) }
                layout.addView(this)
            }
        }
        notice = label("Si Música QF abre su biblioteca, busca las pistas 01 y 02 en Música / AudiFIS.")

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            notice.text = "Esta compilación requiere Android 10 o posterior."
            controls.forEach { it.isEnabled = false }
        }
    }

    private fun play(index: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val launcher = packageManager.getLaunchIntentForPackage(player)
        if (launcher == null) {
            notice.text = "Música QF no está disponible en esta radio."
            return
        }
        controls.forEach { it.isEnabled = false }
        notice.text = "Preparando las dos muestras silenciosas…"

        Thread {
            val file = runCatching { synchronized(sampleLock) { tracks.map(::ensureTrack)[index] } }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                controls.forEach { it.isEnabled = true }
                if (file.isFailure) {
                    notice.text = "Android no pudo guardar las muestras en Música / AudiFIS."
                    return@runOnUiThread
                }
                val view = Intent(Intent.ACTION_VIEW).apply {
                    setPackage(player)
                    setDataAndType(file.getOrThrow(), "audio/wav")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                try {
                    startActivity(view)
                    notice.text = "Abrí la pista en Música QF. Revisa el FIS físico."
                } catch (_: android.content.ActivityNotFoundException) {
                    try {
                        startActivity(launcher)
                        notice.text = "Música QF se abrió. En sus archivos locales busca AudiFIS y reproduce la pista " + (index + 1) + "."
                    } catch (_: Exception) {
                        notice.text = "Abre Música QF desde Inicio y busca Música / AudiFIS."
                    }
                } catch (_: Exception) {
                    notice.text = "Abre Música QF desde Inicio y busca Música / AudiFIS."
                }
            }
        }.start()
    }

    private fun ensureTrack(name: String): Uri {
        val previous = trackStore.getString(name, null)?.let(Uri::parse)
        if (previous != null) {
            val readable = runCatching {
                contentResolver.openFileDescriptor(previous, "r")?.use { it.statSize > 44 } ?: false
            }.getOrDefault(false)
            if (readable) return previous
        }

        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, name)
            put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
            put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/AudiFIS")
            put(MediaStore.Audio.Media.IS_MUSIC, 1)
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
        val uri = contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("MediaStore no devolvió destino")
        try {
            val out = contentResolver.openOutputStream(uri, "w") ?: error("Destino no disponible")
            out.use(SilentWave::write)
            val published = contentResolver.update(uri, ContentValues().apply {
                put(MediaStore.Audio.Media.IS_PENDING, 0)
            }, null, null)
            check(published == 1)
            check(trackStore.edit().putString(name, uri.toString()).commit())
        } catch (e: Exception) {
            runCatching { contentResolver.delete(uri, null, null) }
            throw e
        }
        return uri
    }
}

internal object SilentWave {
    private const val sampleRate = 16000
    private const val samples = sampleRate * 30
    private const val sampleBytes = samples * 2

    fun write(out: OutputStream) {
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + sampleBytes)
        header.put("WAVEfmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16)
        header.putShort(1) // PCM
        header.putShort(1) // Mono
        header.putInt(sampleRate)
        header.putInt(sampleRate * 2)
        header.putShort(2)
        header.putShort(16)
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(sampleBytes)
        out.write(header.array())
        val zero = ByteArray(8192)
        var remaining = sampleBytes
        while (remaining > 0) {
            val count = minOf(remaining, zero.size)
            out.write(zero, 0, count)
            remaining -= count
        }
    }
}
