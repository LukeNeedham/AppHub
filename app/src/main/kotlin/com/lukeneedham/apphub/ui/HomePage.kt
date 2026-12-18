package com.lukeneedham.apphub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lukeneedham.apphub.domain.PullRequestRef
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomePage(
    initialRepo: String?,
    onOpenPullRequest: (PullRequestRef) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWishlist: (String) -> Unit,
    onOpenAllWishlists: () -> Unit,
    onDeleteRepo: (String) -> Unit,
) {
    val viewModel = koinViewModel<HomeViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    HomePageContent(
        state = state,
        initialRepo = initialRepo,
        onRefresh = viewModel::refresh,
        onOpenSettings = onOpenSettings,
        onOpenAllWishlists = onOpenAllWishlists,
        onDeleteRepo = onDeleteRepo,
        newAppPage = { NewAppPage(onOpenSettings = onOpenSettings) },
        appPage = { repo, onOpenMore ->
            AppPage(
                repo = repo,
                onOpenPullRequest = onOpenPullRequest,
                onOpenWishlist = { onOpenWishlist(repo) },
                onOpenMore = onOpenMore,
                onRefreshHome = viewModel::refresh,
                homeLoadCount = state.loadCount,
            )
        },
    )
}
