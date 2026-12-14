package io.github.covershift.audioem

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Fixed read-only property query, no su, no ADB, no vendor IPC or CAN writes. */
class FisStatusService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadScheduledExecutor()
    private var running = false
    private var registered = false
    private var terminalNote = "Detenido"
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (!running || intent.action != ZlinkProbe.ACTION) return
            FisConnectionState.broadcast(intent.getStringExtra("status"), intent.getStringExtra("phoneMode"))
        }
    }
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (running) return START_NOT_STICKY
        try {
            val manager = getSystemService(NotificationManager::class.java) ?: error("No notification manager")
            manager.createNotificationChannel(NotificationChannel("fis_status", "Estado CarPlay", NotificationManager.IMPORTANCE_LOW))
            val open = PendingIntent.getActivity(this, 720, Intent(this, FisStatusActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            startForeground(720, Notification.Builder(this, "fis_status").setContentTitle("Audi FIS: observando ZLINK")
                .setContentText("Solo lectura: no se envía CAN").setSmallIcon(android.R.drawable.ic_menu_info_details)
                .setContentIntent(open).setOngoing(true).build())
            FisConnectionState.begin()
            running = true
            try {
                val filter = IntentFilter(ZlinkProbe.ACTION)
                if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
                else registerReceiver(receiver, filter)
                registered = true
            } catch (_: Exception) { registered = false }
            executor.scheduleWithFixedDelay({
                val value = readProperty()
                FisConnectionState.property(value)
            }, 0L, 2L, TimeUnit.SECONDS)
            handler.postDelayed({
                terminalNote = "Prueba terminada (180 s)"
                stopSelf()
            },180_000L)
        } catch (_: Exception) {
            terminalNote = "No se pudo iniciar"
            FisConnectionState.end(terminalNote)
            stopSelf()
        }
        return START_NOT_STICKY
    }
    private fun readProperty(): String? {
        var process: Process? = null
        return try {
            // Only a single known property; never enumerate properties or execute shell.
            val p = ProcessBuilder("/system/bin/getprop", "zj.phonelink.type")
                .redirectErrorStream(true).start()
            process = p
            if (!p.waitFor(1, TimeUnit.SECONDS) || p.exitValue() != 0) null
            else p.inputStream.bufferedReader(Charsets.UTF_8).use { it.readLine()?.trim() ?: "" }
        } catch (_: Exception) { null }
        finally { process?.destroy() }
    }
    override fun onDestroy() {
        running = false
        executor.shutdownNow()
        handler.removeCallbacksAndMessages(null)
        if (registered) try { unregisterReceiver(receiver) } catch (_: Exception) {}
        FisConnectionState.end(terminalNote)
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}
