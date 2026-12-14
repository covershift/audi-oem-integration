package io.github.covershift.audioem

import android.app.*
import android.content.ComponentName
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.IBinder
import android.os.Looper

class Recorder : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            sample()
            handler.postDelayed(this, 2000)
        }
    }
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("recording","Diagnóstico",NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        startForeground(1, Notification.Builder(this,"recording").setContentTitle("Audi OEM: diagnóstico activo")
            .setSmallIcon(android.R.drawable.ic_menu_info_details).setContentIntent(open).setOngoing(true).build())
        if (!running) { running = true; handler.post(tick) }
        return START_NOT_STICKY
    }
    private fun sample() {
        try {
            val sessions = getSystemService(MediaSessionManager::class.java)
                .getActiveSessions(ComponentName(this,MediaAccess::class.java))
            val selected = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: sessions.firstOrNull()
            val s = when(selected?.playbackState?.state) {
                PlaybackState.STATE_PLAYING -> "PLAYING"
                PlaybackState.STATE_PAUSED -> "PAUSED"
                PlaybackState.STATE_STOPPED -> "STOPPED"
                PlaybackState.STATE_BUFFERING -> "BUFFERING"
                else -> if (sessions.isEmpty()) "NO_SESSION" else "UNKNOWN"
            }
            val m = selected?.metadata
            ReportStore.append(this,s,sessions.size,!m?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank(),
                !m?.getString(MediaMetadata.METADATA_KEY_ARTIST).isNullOrBlank())
        } catch (_: SecurityException) {
            ReportStore.append(this,"ACCESS_DENIED",0,false,false)
        } catch (_: Exception) {
            ReportStore.append(this,"ERROR",0,false,false)
        }
    }
    override fun onDestroy() {
        running = false
        handler.removeCallbacks(tick)
        super.onDestroy()
    }
}
