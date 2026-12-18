package com.lukeneedham.apphub.ui

data class HomeUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val repos: List<RepoSection> = emptyList(),
    /** Counts the loads of Home that finished: the pages of the apps reload from the cache when it changes. */
    val loadCount: Int = 0,
)
