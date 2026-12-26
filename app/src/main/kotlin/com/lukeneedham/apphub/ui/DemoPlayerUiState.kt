package com.lukeneedham.apphub.ui

import com.lukeneedham.apphub.domain.PullRequestDemo

data class DemoPlayerUiState(
    /** The clip to play; null while it is not known, or when the pull request has no such demo ([missing]). */
    val clip: PullRequestDemo? = null,
    /** The PR has no demo at that place (it was closed and its demos were removed, or the link is wrong). */
    val missing: Boolean = false,
)
