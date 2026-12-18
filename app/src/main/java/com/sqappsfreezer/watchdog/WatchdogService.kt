package com.sqappsfreezer.watchdog

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.sqappsfreezer.MainActivity
import com.sqappsfreezer.R

/**
 * Persistent foreground watchdog (specialUse type, Android 14+).
 *
 * HONEST LIMIT: a true Force Stop puts the app in stopped state — no service,
 * alarm, or broadcast can revive it until the user launches it again.
 * The durable freeze (pm disable) is what survives; this service only
 * reconciles state and re-applies profiles while the app is alive.
 */
class WatchdogService : Service() {

    @Volatile private var screenReceiverRegistered = false
    private val screenReceiver = ScreenStateReceiver()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // If the system refuses the FGS (OEM/Doze/permission), never crash with
        // RemoteServiceException -> the app would show "keeps stopping".
        val started = startForegroundSafe(buildNotification())
        if (!started) return START_NOT_STICKY
        // Screen-off automation trigger (dynamic; stays alive with the FGS).
        // Guard: onStartCommand can fire repeatedly (sticky redelivery) —
        // registering twice would double-deliver SCREEN_OFF.
        if (!screenReceiverRegistered) {
            try {
                val filter = android.content.IntentFilter().apply { addAction(Intent.ACTION_SCREEN_OFF) }
                androidx.core.content.ContextCompat.registerReceiver(
                    this, screenReceiver, filter,
                    androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
                )
                screenReceiverRegistered = true
            } catch (e: Exception) {
                // already registered / not permitted
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        try { unregisterReceiver(screenReceiver) } catch (e: Exception) { }
        screenReceiverRegistered = false
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID, "Freeze Watchdog", NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Keeps SQAppsFreezer profiles applied" }
        )

        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val panicIntent = PendingIntent.getBroadcast(
            this, 1,
            Intent(this, PanicReceiver::class.java).setAction(ACTION_PANIC_UNFREEZE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_freeze)
            .setContentTitle("SQAppsFreezer watchdog")
            .setContentText("Freeze profiles active — tap Panic to unfreeze all")
            .setContentIntent(openIntent)
            .addAction(0, "Panic Unfreeze All", panicIntent)
            .setOngoing(true)
            .build()
    }

    private fun startForegroundSafe(notification: Notification): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
        true
    } catch (e: Exception) {
        // ForegroundServiceStartNotAllowedException / missing type / OEM policy: bail out cleanly.
        try { stopSelf() } catch (ignored: Exception) { }
        false
    }

    companion object {
        const val CHANNEL_ID = "sq_watchdog"
        const val NOTIF_ID = 1001
        const val ACTION_PANIC_UNFREEZE = "com.sqappsfreezer.PANIC_UNFREEZE"

        fun start(context: android.content.Context) {
            val intent = Intent(context, WatchdogService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
