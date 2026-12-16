package com.lukeneedham.apphub.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lukeneedham.apphub.domain.PullRequestRef
import com.lukeneedham.apphub.ui.theme.AppTheme

/** The body of one app on Home: its section, which pulls to refresh, and where it is deleted. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppPageContent(
    state: AppUiState,
    onRefresh: () -> Unit,
    onDownload: (String) -> Unit,
    onCancelDownload: (String) -> Unit,
    onInstall: (String) -> Unit,
    onOpen: (String) -> Unit,
    mainBuild: MainBuildActions,
    onOpenPullRequest: (PullRequestRef) -> Unit,
    onDeleteRepo: () -> Unit,
) {
    PullToRefreshBox(
        isRefreshing = state.isLoading,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            if (state.error != null) {
                ErrorCard(state.error, onRetry = onRefresh)
            }
            state.section?.let { section ->
                RepoCard(
                    section = section,
                    onDownload = onDownload,
                    onCancelDownload = onCancelDownload,
                    onInstall = onInstall,
                    onOpen = onOpen,
                    mainBuild = mainBuild,
                    onOpenPullRequest = onOpenPullRequest,
                )
            }
            OutlinedButton(onClick = onDeleteRepo, modifier = Modifier.padding(top = 16.dp)) { Text("Delete repo") }
        }
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        AppPageContent(
            state = AppUiState(isLoading = false, section = RepoSection("LukeNeedham/FlagTutor", emptyList())),
            onRefresh = {},
            onDownload = {},
            onCancelDownload = {},
            onInstall = {},
            onOpen = {},
            mainBuild = MainBuildActions(download = {}, cancelDownload = {}, install = {}, open = {}),
            onOpenPullRequest = {},
            onDeleteRepo = {},
        )
    }
}
