package com.lukeneedham.apphub.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.lukeneedham.common.logger.Logger

/**
 * Called when this app has been replaced by an update (of itself, installed through AppHub), which killed it. The system does not deliver
 * the result of that install to the app: the pending intent for it is cancelled with the old version. So the new version starts itself here, and
 * posts [AppUpdatedNotification] when the permission to draw over other apps is missing, as the system then does not let it start from the background.
 */
class AppUpdatedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ?: return
        Logger.i("AppHub was updated, starting it again (may draw over other apps: ${Settings.canDrawOverlays(context)})", tag = "Install")
        try {
            context.startActivity(launch)
        } catch (e: Exception) {
            Logger.w("Could not start AppHub after its update", e, tag = "Install")
        }
        // With the permission to draw over other apps the start above works, and the notice would only be left behind
        if (Settings.canDrawOverlays(context)) return
        try {
            AppUpdatedNotification.post(context, launch)
        } catch (e: Exception) {
            Logger.w("Could not post the update notification", e, tag = "Install")
        }
    }
}
