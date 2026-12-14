package io.github.covershift.audioem

import android.app.*
import android.content.ComponentName
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.os.Build
import android.media.MediaMetadata
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.IBinder
import android.os.Looper

class Recorder : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var registered = false
    private var signal = "NONE"
    private var mode = "UNKNOWN"
    private var installed = false
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (!running) return
            when (intent.action) {
                ZlinkProbe.ACTION -> {
                    signal = ZlinkProbe.status(intent.getStringExtra("status"))
                    val reportedMode = ZlinkProbe.mode(intent.getStringExtra("phoneMode"))
                    if (reportedMode != "UNKNOWN") mode = reportedMode
                    if (signal == "DISCONNECT") mode = "UNKNOWN"
                }
                ZlinkProbe.QF_MUSIC -> signal = "QF_MUSIC"
                else -> return
            }
            // External broadcasts are untrusted observations, never vehicle commands.
            sample()
            signal = "NONE"
        }
    }
    private var lastTrack: Pair<String?, String?>? = null
    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            sample()
            handler.postDelayed(this, 2000)
        }
    }
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = getSystemService(NotificationManager::class.java) ?: run { stopSelf(); return START_NOT_STICKY }
        manager.createNotificationChannel(NotificationChannel("recording","Diagnóstico",NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        startForeground(1, Notification.Builder(this,"recording").setContentTitle("Audi OEM: diagnóstico activo")
            .setSmallIcon(android.R.drawable.ic_menu_info_details).setContentIntent(open).setOngoing(true).build())
        if (!running) {
            running = true
            lastTrack = null
            installed = try { packageManager.getPackageInfo(ZlinkProbe.PACKAGE, 0); true } catch (_: Exception) { false }
            val filter = IntentFilter(ZlinkProbe.ACTION).apply { addAction(ZlinkProbe.QF_MUSIC) }
            try {
                if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
                else registerReceiver(receiver, filter)
                registered = true
            } catch (_: Exception) { registered = false }
            handler.post(tick)
        }
        return START_NOT_STICKY
    }
    private fun sample() {
        try {
            val mediaManager = getSystemService(MediaSessionManager::class.java) ?: error("Media manager unavailable")
            val sessions = mediaManager.getActiveSessions(ComponentName(this,MediaAccess::class.java))
            val zlink = sessions.filter { it.packageName == ZlinkProbe.PACKAGE }
            val selected = zlink.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: zlink.firstOrNull()
            val owner = if (selected != null) "ZLINK" else if (sessions.isEmpty()) "NONE" else "OTHER"
            val s = when(selected?.playbackState?.state) {
                PlaybackState.STATE_PLAYING -> "PLAYING"
                PlaybackState.STATE_PAUSED -> "PAUSED"
                PlaybackState.STATE_STOPPED -> "STOPPED"
                PlaybackState.STATE_BUFFERING -> "BUFFERING"
                else -> if (sessions.isEmpty()) "NO_SESSION" else "UNKNOWN"
            }
            val m = selected?.metadata
            // Compare in memory only; never persist the actual title or artist.
            val title = m?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
                ?: m?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            val artist = m?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
                ?: m?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            val current = if (title.isNullOrBlank() && artist.isNullOrBlank()) null else title to artist
            val changed = current != null && current != lastTrack
            lastTrack = current
            ReportStore.append(this,s,sessions.size,!title.isNullOrBlank(),!artist.isNullOrBlank(),changed, owner, signal, mode, installed, registered, zlink.size)
        } catch (_: SecurityException) {
            lastTrack = null
            ReportStore.append(this,"ACCESS_DENIED",0,false,false, owner="UNKNOWN", signal=signal, mode=mode, installed=installed, listening=registered)
        } catch (_: Exception) {
            lastTrack = null
            ReportStore.append(this,"ERROR",0,false,false, owner="UNKNOWN", signal=signal, mode=mode, installed=installed, listening=registered)
        }
    }
    override fun onDestroy() {
        running = false
        handler.removeCallbacks(tick)
        if (registered) { unregisterReceiver(receiver); registered = false }
        lastTrack = null
        super.onDestroy()
    }
}
