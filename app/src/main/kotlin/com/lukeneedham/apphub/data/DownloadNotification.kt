package com.lukeneedham.apphub.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.ActiveDownload

/** The ongoing notification of the downloads that are running. It opens the app when tapped. */
object DownloadNotification {
    const val id = 2
    private const val channelId = "downloads"
    private const val percent = 100

    fun build(context: Context, active: List<ActiveDownload>): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Downloads", NotificationManager.IMPORTANCE_LOW)
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_download)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launch ->
            builder.setContentIntent(PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        }
        val single = active.singleOrNull()
        when {
            single != null -> {
                builder.setContentTitle("Downloading ${single.name}")
                val total = single.total
                if (total != null && total > 0) {
                    val done = (single.bytes * percent / total).toInt().coerceIn(0, percent)
                    builder.setContentText("$done%").setProgress(percent, done, false)
                } else {
                    builder.setProgress(0, 0, true)
                }
            }
            active.isEmpty() -> builder.setContentTitle("Downloading").setProgress(0, 0, true)
            else -> builder.setContentTitle("Downloading ${active.size} apps").setProgress(0, 0, true)
        }
        return builder.build()
    }
}
