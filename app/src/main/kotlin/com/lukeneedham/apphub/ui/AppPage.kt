package com.lukeneedham.apphub.ui

import androidx.compose.runtime.Composable
import com.lukeneedham.apphub.domain.PullRequestRef

/**
 * One app of the pager. It has no view model of its own: Home loads every app at once, so this shows the section of
 * [repo] from [homeState] and hands every action to [home]. A refresh here is a refresh of Home.
 */
@Composable
fun AppPage(
    repo: String,
    homeState: HomeUiState,
    home: HomeViewModel,
    onOpenPullRequest: (PullRequestRef) -> Unit,
    onOpenWishlist: () -> Unit,
    onOpenMore: () -> Unit,
    onOpenNewAppProgress: (String) -> Unit,
) {
    AppPageContent(
        section = homeState.repos.firstOrNull { it.repo == repo },
        isLoading = homeState.isLoading,
        error = homeState.error,
        onRefresh = home::refresh,
        onDownload = home::download,
        onCancelDownload = home::cancelDownload,
        onInstall = home::install,
        onOpen = home::open,
        mainBuild = MainBuildActions(
            download = home::downloadMain,
            cancelDownload = home::cancelMain,
            install = home::installMain,
            open = home::openMain,
        ),
        onOpenPullRequest = onOpenPullRequest,
        onOpenWishlist = onOpenWishlist,
        onOpenMore = onOpenMore,
        onRetryCreation = home::retryCreation,
        onOpenNewAppProgress = onOpenNewAppProgress,
    )
}
