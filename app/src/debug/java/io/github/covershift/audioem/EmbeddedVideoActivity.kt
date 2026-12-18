package io.github.covershift.audioem

import android.app.Activity
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.VideoView

class EmbeddedVideoActivity : Activity() {
    private lateinit var video: VideoView
    private lateinit var playback: Button
    private lateinit var status: TextView
    private lateinit var session: MediaSession
    private var playingOrLoading = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val padding = (12 * resources.displayMetrics.density).toInt()
            setPadding(padding, padding, padding, padding)
        }
        setContentView(layout)

        val screen = FrameLayout(this)
        layout.addView(screen, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        video = VideoView(this).apply {
            screen.addView(this, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT, Gravity.CENTER))
        }
        status = TextView(this).apply {
            text = "Video integrado · prueba con el auto estacionado"
            textSize = 17f
            gravity = Gravity.CENTER
            layout.addView(this)
        }
        playback = Button(this).apply {
            text = "REPRODUCIR VIDEO"
            setOnClickListener { if (playingOrLoading) stopVideo() else startVideo() }
            layout.addView(this)
        }
        session = MediaSession(this, "AudiFIS-Video")
        session.setCallback(object : MediaSession.Callback() {
            override fun onPause() = stopVideo()
            override fun onStop() = stopVideo()
        })
        video.setOnPreparedListener { player ->
            if (playingOrLoading) {
                player.isLooping = true
                player.setVolume(0.25f, 0.25f)
                session.setMetadata(MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, "Video FIS")
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, video.duration.toLong())
                    .build())
                video.start()
                session.setPlaybackState(PlaybackState.Builder()
                    .setActions(PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_STOP)
                    .setState(PlaybackState.STATE_PLAYING, 0, 1f, SystemClock.elapsedRealtime())
                    .build())
                session.isActive = true
                status.text = "Reproduciendo dentro del APK"
            }
        }
        video.setOnErrorListener { _, _, _ ->
            stopVideo()
            status.text = "El reproductor de Android no pudo abrir el video integrado."
            true
        }
    }

    private fun startVideo() {
        playingOrLoading = true
        playback.text = "DETENER VIDEO"
        status.text = "Cargando video…"
        video.setVideoURI(Uri.parse("android.resource://$packageName/${R.raw.flower_demo}"))
    }

    private fun stopVideo() {
        playingOrLoading = false
        video.stopPlayback()
        playback.text = "REPRODUCIR VIDEO"
        status.text = "Video integrado · prueba con el auto estacionado"
        session.setPlaybackState(PlaybackState.Builder()
            .setState(PlaybackState.STATE_STOPPED, 0, 0f)
            .build())
        session.isActive = false
    }

    override fun onPause() {
        stopVideo()
        super.onPause()
    }

    override fun onDestroy() {
        session.release()
        super.onDestroy()
    }
}
