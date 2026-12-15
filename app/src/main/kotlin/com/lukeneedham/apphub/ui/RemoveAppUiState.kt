package com.lukeneedham.apphub.ui

import com.lukeneedham.apphub.domain.RepoState

data class RemoveAppUiState(
    /** The repo, `owner/name`. */
    val repo: String,
    /** Whether there is a GitHub token (Settings): without one the workflow cannot be started. */
    val signedIn: Boolean = false,
    val repoState: RepoState = RepoState.Checking,
    /** The clean up was asked for and GitHub took the request. */
    val cleanUpStarted: Boolean = false,
    val isStartingCleanUp: Boolean = false,
    val error: String? = null,
) {
    /** The name of the app and of its repo. */
    val name: String get() = repo.substringAfter('/')

    /** Only once the repo is seen to be gone, and only once: the workflow refuses a live repo anyway. */
    val canCleanUp: Boolean
        get() = signedIn && repoState == RepoState.Gone && !isStartingCleanUp && !cleanUpStarted
}
