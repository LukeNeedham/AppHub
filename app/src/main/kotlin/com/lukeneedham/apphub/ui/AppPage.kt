package com.lukeneedham.apphub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lukeneedham.apphub.domain.PullRequestRef
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppPage(
    repo: String,
    onOpenPullRequest: (PullRequestRef) -> Unit,
    onOpenWishlist: () -> Unit,
    onOpenMore: () -> Unit,
    /** Called when the user refreshes this page: Home's own list (and so the badge of the icon row) is loaded again too. */
    onRefreshHome: () -> Unit = {},
    /** Changes whenever Home finished loading every app: this page then shows what Home found. */
    homeLoadCount: Int = 0,
) {
    val viewModel = koinViewModel<AppViewModel>(key = repo, parameters = { parametersOf(repo) })
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    // Also on first composition: the view model may have outlived the page while Home loaded. Reading the cache is cheap
    LaunchedEffect(homeLoadCount) {
        if (homeLoadCount > 0) viewModel.reloadFromCache()
    }
    AppPageContent(
        state = state,
        onRefresh = {
            viewModel.refresh()
            onRefreshHome()
        },
        onDownload = viewModel::download,
        onCancelDownload = viewModel::cancelDownload,
        onInstall = viewModel::install,
        onOpen = viewModel::open,
        mainBuild = MainBuildActions(
            download = { viewModel.downloadMain() },
            cancelDownload = { viewModel.cancelMain() },
            install = { viewModel.installMain() },
            open = { viewModel.openMain() },
        ),
        onOpenPullRequest = onOpenPullRequest,
        onOpenWishlist = onOpenWishlist,
        onOpenMore = onOpenMore,
    )
}
