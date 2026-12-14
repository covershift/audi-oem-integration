package io.github.covershift.audioem

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper

/**
 * User-initiated bounded read-only trial. No shell, root, escalation, vendor IPC,
 * sockets, CAN or log uploads. READ_LOGS may be denied by Android.
 */
class ZlinkLogcatService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val processLock = Any()
    private var child: Process? = null
    @Volatile private var cancelled = false
    private var runId = 0L
    private var worker: Thread? = null

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (runId != 0L) return START_NOT_STICKY
        val granted = checkSelfPermission(Manifest.permission.READ_LOGS) == PackageManager.PERMISSION_GRANTED
        runId = ZlinkLogState.begin(granted, System.currentTimeMillis())
        val id = runId
        try {
            val manager = getSystemService(NotificationManager::class.java) ?: error("Notification unavailable")
            manager.createNotificationChannel(
                NotificationChannel("zlink_log_probe", "Prueba ZLINK", NotificationManager.IMPORTANCE_LOW)
            )
            val open = PendingIntent.getActivity(this, 601,
                Intent(this, ZlinkLogcatActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            startForeground(601, Notification.Builder(this, "zlink_log_probe")
                .setContentTitle("Prueba ZLINK: lectura local")
                .setContentText("Captura limitada; sin envío de información")
                .setSmallIcon(android.R.drawable.ic_menu_info_details)
                .setContentIntent(open).setOngoing(true).build())
            handler.postDelayed({ complete(id, ZlinkLogPhase.TIMEOUT) }, 120_000L)
            worker = Thread({ capture(id) }, "zlink-logcat-probe").apply {
                isDaemon = true
                start()
            }
        } catch (_: Exception) {
            complete(id, ZlinkLogPhase.ERROR)
        }
        return START_NOT_STICKY
    }
    private fun capture(id: Long) {
        var local: Process? = null
        var result = ZlinkLogPhase.ENDED
        try {
            val started = ProcessBuilder(
                "/system/bin/logcat", "-b", "main", "-T", "1",
                "-v", "threadtime", "-v", "epoch", "btopt:D", "*:S"
            ).redirectErrorStream(true).start()
            local = started
            synchronized(processLock) {
                if (cancelled) {
                    started.destroy()
                    return
                }
                child = started
            }
            started.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                while (!cancelled) {
                    val line = reader.readLine() ?: break
                    ZlinkLogParser.parse(line)?.let { ZlinkLogState.accept(id, it) }
                }
            }
        } catch (_: Exception) {
            result = ZlinkLogPhase.ERROR
        } finally {
            local?.destroy()
            synchronized(processLock) { if (child === local) child = null }
            if (!cancelled) handler.post { complete(id, result) }
        }
    }
    private fun complete(id: Long, phase: ZlinkLogPhase) {
        if (runId != id || id == 0L) return
        ZlinkLogState.finish(id, phase)
        shutdown()
        stopSelf()
    }
    private fun shutdown() {
        cancelled = true
        handler.removeCallbacksAndMessages(null)
        // Destroy the child to release the reader; never wait on the UI thread.
        synchronized(processLock) { child?.destroy(); child = null }
        worker?.interrupt()
        worker = null
        runId = 0L
    }
    override fun onDestroy() {
        if (runId != 0L) ZlinkLogState.finish(runId, ZlinkLogPhase.STOPPED)
        shutdown()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}
