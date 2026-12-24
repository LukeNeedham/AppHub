package com.lukeneedham.apphub.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Binder
import android.os.Build
import com.lukeneedham.apphub.domain.NotesAccess
import com.lukeneedham.apphub.domain.NotesCaller
import com.lukeneedham.apphub.domain.NotesVerdict

/** Refuses every caller that AppHub did not install, and says which repo an app is of (see [NotesAccess]). */
class NotesCallerGate(private val context: Context) {

    private val installs by lazy { PrefsInstallTracker(context) }

    /** The caller, or a `SecurityException` that says why not. */
    fun identify(): NotesCaller {
        val packageManager = context.packageManager
        val packages = packageManager.getPackagesForUid(Binder.getCallingUid()).orEmpty().toList()
        return when (
            val verdict = NotesAccess.identify(packages, { installerOf(packageManager, it) }, context.packageName) { installs.repoOfPackage(it) }
        ) {
            is NotesVerdict.Admitted -> verdict.caller
            NotesVerdict.NotInstalledByAppHub -> throw SecurityException("The notes are only for the apps that AppHub installed")
            NotesVerdict.UnknownRepo ->
                throw SecurityException("AppHub does not know which repo this app is of: install it again from AppHub, which then records it")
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
