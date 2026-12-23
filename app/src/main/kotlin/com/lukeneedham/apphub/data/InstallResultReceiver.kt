package com.lukeneedham.apphub.data

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import com.lukeneedham.apphub.ui.ApkDownloads
import com.lukeneedham.common.logger.Logger
import org.koin.core.context.GlobalContext

/** Gets the result of an install session of [AndroidApkInstaller]: opens the system's confirmation when the user has to confirm, and logs the rest. */
class InstallResultReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirm == null) {
                    Logger.w("The install needs the user, but gave no screen to ask on", tag = "Install")
                    return
                }
                try {
                    context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e: Exception) {
                    Logger.e("Could not open the install confirmation", e, tag = "Install")
                }
                // The system lets the confirmation open at once only while AppHub is on screen: otherwise the notification does, when it is tapped
                if (!isOnScreen()) {
                    try {
                        InstallReadyNotification.post(context, confirm)
                    } catch (e: Exception) {
                        Logger.w("Could not post the install notification", e, tag = "Install")
                    }
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                InstallReadyNotification.cancel(context)
                Logger.i("Install finished", tag = "Install")
                // The install finishes after AppHub may already be back on screen, so tell it now
                GlobalContext.getOrNull()?.get<ApkDownloads>()?.onInstallFinished()
            }
            else -> {
                InstallReadyNotification.cancel(context)
                Logger.w("Install failed, status $status: $message", tag = "Install")
            }
        }
    }

    private fun isOnScreen(): Boolean {
        val info = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(info)
        return info.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE
    }
}
