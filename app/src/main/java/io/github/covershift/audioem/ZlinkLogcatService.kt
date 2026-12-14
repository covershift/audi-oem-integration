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
 * User-initiated root-assisted trial on the verified owner device.
 * Standard su consent only; fixed, bounded, read-only log command.
 * No property changes, vendor IPC, sockets, CAN, or uploads.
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
                .setContentTitle("Prueba ZLINK ROOT: lectura local")
                .setContentText("Captura limitada; sin envío de información")
                .setSmallIcon(android.R.drawable.ic_menu_info_details)
                .setContentIntent(open).setOngoing(true).build())
            handler.postDelayed({ complete(id, ZlinkLogPhase.TIMEOUT) }, 165_000L)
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
            val started = startRootProcess()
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
                    if (line.startsWith("AUDIOEM_ROOT:") || line.startsWith("AUDIOEM_LOG_CLOSED:") || line.startsWith("AUDIOEM_FILE:")) {
                        ZlinkLogState.rootMarker(id, line)
                    } else {
                        val event = ZlinkLogParser.parse(line) ?: ZlinkLogParser.parseFile(line, System.currentTimeMillis())
                        event?.let { ZlinkLogState.accept(id, it) }
                    }
                }
            }
        } catch (_: java.io.IOException) {
            if (local == null) ZlinkLogState.rootMarker(id, "AUDIOEM_ROOT:UNAVAILABLE")
            result = ZlinkLogPhase.ERROR
        } catch (_: Exception) {
            result = ZlinkLogPhase.ERROR
        } finally {
            local?.destroy()
            synchronized(processLock) { if (child === local) child = null }
            if (!cancelled) handler.post {
                if (ZlinkLogState.snapshot().id == id && ZlinkLogState.snapshot().root == ZlinkRootStatus.PENDING)
                    ZlinkLogState.rootMarker(id, "AUDIOEM_ROOT:DENIED")
                complete(id, result)
            }
        }
    }
    private fun startRootProcess(): Process {
        // Fallback paths only when a binary cannot be started, never when root was denied.
        var failure: java.io.IOException? = null
        for (binary in listOf("su", "/system/xbin/su", "/system/bin/su", "/sbin/su", "/su/bin/su")) {
            try {
                return ProcessBuilder(binary, "-c", ZlinkRootCommand.script)
                    .redirectErrorStream(true).start()
            } catch (e: java.io.IOException) { failure = e }
        }
        throw failure ?: java.io.IOException("su unavailable")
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
