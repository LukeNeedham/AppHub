package com.lukeneedham.apphub.data

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

/**
 * A foreground service that does no work itself: its notification keeps the process of the app alive while a download runs, so that closing
 * the app does not stop it (the downloads run in the application scope). [AndroidDownloadNotifier] starts and stops it.
 */
class DownloadService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = DownloadNotification.build(this, emptyList())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(DownloadNotification.id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(DownloadNotification.id, notification)
        }
        return START_NOT_STICKY
    }
}
