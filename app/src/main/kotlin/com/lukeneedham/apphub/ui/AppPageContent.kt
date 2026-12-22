package com.lukeneedham.apphub.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lukeneedham.apphub.domain.PullRequestRef
import com.lukeneedham.apphub.ui.theme.AppTheme

/** The body of one app on Home: its two cards, which pull to refresh. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppPageContent(
    section: RepoSection?,
    isLoading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onDownload: (String) -> Unit,
    onCancelDownload: (String) -> Unit,
    onInstall: (String) -> Unit,
    onOpen: (String) -> Unit,
    mainBuild: MainBuildActions,
    onOpenPullRequest: (PullRequestRef) -> Unit,
    onOpenWishlist: () -> Unit,
    onOpenMore: () -> Unit,
    onRetryCreation: (String) -> Unit,
    onOpenNewAppProgress: (String) -> Unit,
) {
    PullToRefreshBox(
        isRefreshing = isLoading,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            if (error != null) {
                ErrorCard(error, onRetry = onRefresh)
            }
            val creation = section?.creation
            if (creation != null) {
                NewAppCreationCard(creation, onRetry = { onRetryCreation(creation.name) }, onOpenProgress = { onOpenNewAppProgress(creation.name) })
            } else section?.let { section ->
                RepoCard(
                    section = section,
                    onDownload = onDownload,
                    onCancelDownload = onCancelDownload,
                    onInstall = onInstall,
                    onOpen = onOpen,
                    mainBuild = mainBuild,
                    onOpenPullRequest = onOpenPullRequest,
                    onOpenWishlist = onOpenWishlist,
                    onOpenMore = onOpenMore,
                )
            }
        }
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        AppPageContent(
            section = RepoSection("LukeNeedham/FlagTutor", emptyList()),
            isLoading = false,
            error = null,
            onRefresh = {},
            onDownload = {},
            onCancelDownload = {},
            onInstall = {},
            onOpen = {},
            mainBuild = MainBuildActions(download = {}, cancelDownload = {}, install = {}, open = {}),
            onOpenPullRequest = {},
            onOpenWishlist = {},
            onOpenMore = {},
            onRetryCreation = {},
            onOpenNewAppProgress = {},
        )
    }
}
