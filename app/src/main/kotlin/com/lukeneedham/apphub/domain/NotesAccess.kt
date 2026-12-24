package com.lukeneedham.apphub.domain

/**
 * The gate of the notes provider. The debug keystores are public and one per app, so no permission could tell the apps apart: a caller is let in only when AppHub
 * installed it (or it is AppHub). There is no list of packages.
 */
object NotesAccess {
    /** Whether a package, installed by [installer] (null when unknown, such as `adb` or a file manager), may use the notes. */
    fun isAllowed(callerPackage: String, installer: String?, ownPackage: String): Boolean =
        callerPackage == ownPackage || (installer != null && installer == ownPackage)

    /** A uid can share several packages: every one of them must pass. No package at all is refused. */
    fun isUidAllowed(callerPackages: List<String>, installerOf: (String) -> String?, ownPackage: String): Boolean =
        callerPackages.isNotEmpty() && callerPackages.all { isAllowed(it, installerOf(it), ownPackage) }
}
