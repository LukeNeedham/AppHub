package com.lukeneedham.apphub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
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
    onOpenFeedbackNotes: (String) -> Unit,
    onDeleteRepo: (String) -> Unit,
    onNewAppCreated: (String) -> Unit,
) {
    val viewModel = koinViewModel<HomeViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    // Live updates only while Home is on screen: the loop stops when the app or the page goes away
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) { viewModel.watch() }
    }
    HomePageContent(
        state = state,
        initialRepo = initialRepo,
        onRefresh = viewModel::refresh,
        onOpenSettings = onOpenSettings,
        onOpenAllWishlists = onOpenAllWishlists,
        onDeleteRepo = onDeleteRepo,
        newAppPage = { NewAppPage(onOpenSettings = onOpenSettings, onCreated = onNewAppCreated) },
        appPage = { repo, onOpenMore ->
            AppPage(
                repo = repo,
                homeState = state,
                home = viewModel,
                onOpenPullRequest = onOpenPullRequest,
                onOpenWishlist = { onOpenWishlist(repo) },
                onOpenFeedbackNotes = { onOpenFeedbackNotes(repo) },
                onOpenMore = onOpenMore,
            )
        },
    )
}
