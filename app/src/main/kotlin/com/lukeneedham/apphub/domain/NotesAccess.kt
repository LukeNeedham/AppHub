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

    /**
     * Who is calling, once the installer check passed: AppHub itself (it sees every note), or the app of one repo (it sees only that repo's notes). The repo comes from
     * what AppHub recorded when it downloaded the app ([repoOf], by package), so an app cannot say it is another one. An app that AppHub installed but has no
     * record of (it was installed before AppHub recorded packages), or that shares its uid with apps of other repos, is [NotesVerdict.UnknownRepo].
     */
    fun identify(callerPackages: List<String>, installerOf: (String) -> String?, ownPackage: String, repoOf: (String) -> String?): NotesVerdict {
        if (!isUidAllowed(callerPackages, installerOf, ownPackage)) return NotesVerdict.NotInstalledByAppHub
        if (ownPackage in callerPackages) return NotesVerdict.Admitted(NotesCaller.AppHub)
        val repos = callerPackages.map(repoOf)
        val repo = repos.distinct().singleOrNull() ?: return NotesVerdict.UnknownRepo
        return NotesVerdict.Admitted(NotesCaller.App(repo))
    }
}

/** Who uses the notes provider. */
sealed interface NotesCaller {
    /** AppHub itself: every note. */
    data object AppHub : NotesCaller

    /** An app of [repo] (`owner/name`, as AppHub knows it): only the notes of that repo. */
    data class App(val repo: String) : NotesCaller
}

sealed interface NotesVerdict {
    data class Admitted(val caller: NotesCaller) : NotesVerdict

    /** The caller was not installed by AppHub. */
    data object NotInstalledByAppHub : NotesVerdict

    /** AppHub installed it, but does not know which repo it is of. */
    data object UnknownRepo : NotesVerdict
}
