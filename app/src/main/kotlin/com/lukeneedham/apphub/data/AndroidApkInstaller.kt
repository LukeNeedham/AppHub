package com.lukeneedham.apphub.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.lukeneedham.apphub.domain.ApkInstaller
import com.lukeneedham.apphub.domain.InstallLaunch
import com.lukeneedham.common.logger.Logger
import java.io.File
import kotlin.concurrent.thread

/**
 * Installs through the [PackageInstaller] session API, as an app store does, and not by handing the file to the system with an
 * `ACTION_VIEW` intent. That matters: from Android 13 an app installed from a file is "restricted" (its accessibility service cannot be
 * switched on until the user allows restricted settings in its app info, again after every update), and an app installed through a
 * session is not. The result comes back to [InstallResultReceiver].
 */
class AndroidApkInstaller(private val context: Context) : ApkInstaller {

    override fun install(file: File): InstallLaunch {
        if (!context.packageManager.canRequestPackageInstalls()) {
            val settings = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settings)
            return InstallLaunch.NeedsPermission
        }
        // Copying the APK into the session takes a while for a big one, so not on the main thread
        thread(name = "apk-install") {
            try {
                commit(file)
            } catch (e: Exception) {
                Logger.e("Could not start the install of ${file.name}", e, tag = "Install")
            }
        }
        return InstallLaunch.Launched
    }

    private fun commit(file: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // An update by the installer that installed the app can go through without a prompt; otherwise the user is asked as usual
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                // Makes AppHub the update owner of what it installs, so later updates are not held up by another store's claim on them
                setRequestUpdateOwnership(true)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                setPackageSource(PackageInstaller.PACKAGE_SOURCE_STORE)
            }
        }
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            file.inputStream().use { input ->
                session.openWrite(file.name, 0, file.length()).use { output ->
                    input.copyTo(output)
                    session.fsync(output)
                }
            }
            val result = Intent(context, InstallResultReceiver::class.java)
            // Mutable, because the system adds the status to it
            val pending = PendingIntent.getBroadcast(
                context,
                sessionId,
                result,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            session.commit(pending.intentSender)
        }
        Logger.i("Install session $sessionId committed for ${file.name}", tag = "Install")
    }

    override fun open(packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }
}
