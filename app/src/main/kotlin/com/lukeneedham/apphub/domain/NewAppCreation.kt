package com.lukeneedham.apphub.domain

/**
 * A project being created, kept in memory only ([NewAppCreations]). [error] is set when the creation stopped with a message to show;
 * a run that ended without success is a [NewAppProgress.Failed] instead.
 */
data class NewAppCreation(
    val name: String,
    val stack: NewAppStack,
    val isPrivate: Boolean,
    val progress: NewAppProgress = NewAppProgress.CreatingRepo,
    val error: String? = null,
) {
    /** The repo it is making or has made, `owner/name`. */
    val repo: String get() = "$GITHUB_OWNER/$name"

    val isFailed: Boolean get() = error != null || progress is NewAppProgress.Failed

    val isDone: Boolean get() = progress is NewAppProgress.Done

    val inProgress: Boolean get() = !isFailed && !isDone

    /** Whether the repo exists already, so that a new try only has to start its setup again. */
    val repoExists: Boolean get() = progress !is NewAppProgress.CreatingRepo
}
