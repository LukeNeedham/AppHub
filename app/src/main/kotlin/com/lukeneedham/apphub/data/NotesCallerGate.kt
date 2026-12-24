package com.lukeneedham.apphub.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Binder
import android.os.Build
import com.lukeneedham.apphub.domain.NotesAccess

/** Refuses every caller that AppHub did not install (see [NotesAccess]). */
class NotesCallerGate(private val context: Context) {

    fun enforce() {
        val packageManager = context.packageManager
        val packages = packageManager.getPackagesForUid(Binder.getCallingUid()).orEmpty().toList()
        if (!NotesAccess.isUidAllowed(packages, { installerOf(packageManager, it) }, context.packageName)) {
            throw SecurityException("The notes are only for the apps that AppHub installed")
        }
    }

    @Suppress("DEPRECATION")
    private fun installerOf(packageManager: PackageManager, packageName: String): String? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            packageManager.getInstallSourceInfo(packageName).installingPackageName
        } else {
            packageManager.getInstallerPackageName(packageName)
        }
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }
}
