package com.lukeneedham.apphub.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.lukeneedham.apphub.R

/**
 * The notification that an app is ready to install, which opens the system's confirmation. The confirmation is also opened at once, but the
 * system may not let AppHub do that from the background (it can without the permission to draw over other apps). It goes away when the
 * install ends, whichever way.
 */
object InstallReadyNotification {
    private const val channelId = "install_ready"
    private const val notificationId = 3

    fun post(context: Context, confirm: Intent) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(channelId, "Ready to install", NotificationManager.IMPORTANCE_HIGH))
        }
        val open = PendingIntent.getActivity(context, 0, confirm, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_install)
            .setContentTitle("Ready to install")
            .setContentText("Tap to install the app AppHub downloaded")
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        manager.notify(notificationId, notification)
    }

    fun cancel(context: Context) {
        context.getSystemService(NotificationManager::class.java)?.cancel(notificationId)
    }
}
