package com.lukeneedham.apphub.data

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.lukeneedham.apphub.domain.ActiveDownload
import com.lukeneedham.apphub.domain.DownloadNotifier
import com.lukeneedham.common.logger.Logger

/** Starts [DownloadService] while any download runs, stops it when none does, and keeps its notification up to date. Used on the main thread. */
class AndroidDownloadNotifier(private val context: Context) : DownloadNotifier {

    private var running = false
    private var shownAt = 0L

    override fun show(active: List<ActiveDownload>) {
        val service = Intent(context, DownloadService::class.java)
        if (active.isEmpty()) {
            if (running) {
                running = false
                context.stopService(service)
            }
            return
        }
        if (!running) {
            running = true
            try {
                ContextCompat.startForegroundService(context, service)
            } catch (e: Exception) {
                // The downloads still run while the app is open
                running = false
                Logger.w("Could not keep the downloads alive in the background", e, tag = "Download")
                return
            }
        }
        // The progress comes many times a second: the notification need not follow every one
        val now = System.currentTimeMillis()
        if (now - shownAt < MIN_UPDATE_MILLIS && shownAt != 0L) return
        shownAt = now
        context.getSystemService(NotificationManager::class.java)?.notify(DownloadNotification.id, DownloadNotification.build(context, active))
    }

    private companion object {
        const val MIN_UPDATE_MILLIS = 500L
    }
}
