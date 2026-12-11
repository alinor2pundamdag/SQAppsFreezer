package com.sqappsfreezer.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.sqappsfreezer.MainActivity
import com.sqappsfreezer.R

/**
 * Completion notifications for the bulk actions (Freeze All / Unfreeze All).
 * Silent if the user never granted POST_NOTIFICATIONS — never crashes.
 */
object ActionsNotifier {
    private const val CHANNEL_ID = "sq_actions"
    const val ID_FREEZE_ALL = 2001
    const val ID_UNFREEZE_ALL = 2002

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Freeze / Unfreeze results",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Alerts when Freeze All or Unfreeze All finishes" }
            )
        }
    }

    fun result(ctx: Context, id: Int, title: String, text: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            ensureChannel(ctx)
            val open = PendingIntent.getActivity(
                ctx, 0,
                Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val n = NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_freeze)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .build()
            NotificationManagerCompat.from(ctx).notify(id, n)
        } catch (e: Exception) {
            // Missing permission / OEM channel policy — stay silent.
        }
    }
}
