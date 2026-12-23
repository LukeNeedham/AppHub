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
 * The notification that says AppHub was updated and opens it. After an update of AppHub itself the system may refuse to start the
 * app from the background, so [AppUpdatedReceiver] tries to start it and posts this as well; opening the app takes it down again.
 */
object AppUpdatedNotification {
    private const val channelId = "app_updated"
    private const val notificationId = 1

    fun post(context: Context, launch: Intent) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(channelId, "Updates of AppHub", NotificationManager.IMPORTANCE_HIGH))
        }
        val open = PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_open)
            .setContentTitle("AppHub was updated")
            .setContentText("Tap to open it")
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
