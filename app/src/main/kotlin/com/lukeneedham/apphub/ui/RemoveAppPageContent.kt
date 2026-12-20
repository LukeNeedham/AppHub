package com.lukeneedham.apphub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.REMOVE_APP_RUNS_URL
import com.lukeneedham.apphub.domain.RepoState
import com.lukeneedham.apphub.domain.deleteRepoUrl
import com.lukeneedham.apphub.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RemoveAppPageContent(
    state: RemoveAppUiState,
    onCleanUp: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val background = AppTheme.current.colors.background
    Scaffold(
        containerColor = background,
        topBar = {
            TopAppBar(
                title = { Text("Delete ${state.name}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                },
                actions = { PageDebugButton("RemoveAppPage") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = background),
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                "Step 1. Delete the repo on GitHub. AppHub never deletes it: it holds no token that can, so the " +
                    "deletion is yours, behind GitHub's own confirmation.",
                style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
            )
            Button(
                onClick = { uriHandler.openUri(deleteRepoUrl(state.repo)) },
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
            ) { Text("Open the delete page on GitHub") }

            Text(
                "Step 2. Once it is deleted, clean up: a workflow of ci-workflows takes ${state.name} out of apps.json. It checks " +
                    "again that the repo is gone, and refuses if it is not.",
                style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
            )
            if (!state.signedIn) {
                Text(
                    "A GitHub token with the Actions permission is needed to start it. Add one in Settings.",
                    style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
                    color = AppTheme.current.colors.text.secondary,
                )
                OutlinedButton(onClick = onOpenSettings, shape = CircleShape) { Text("Open Settings") }
            }
            Text(repoStateText(state.repoState), style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp), color = AppTheme.current.colors.text.secondary)
            OutlinedButton(
                onClick = onCleanUp,
                enabled = state.canCleanUp,
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
            ) { Text(if (state.isStartingCleanUp) "Starting…" else "Repo is deleted, clean up") }

            if (state.cleanUpStarted) {
                Text(
                    "Started. ${state.name} leaves apps.json in a minute, and the next sync stops looking for it.",
                    style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
                )
                TextButton(onClick = { uriHandler.openUri(REMOVE_APP_RUNS_URL) }) { Text("Watch the run") }
            }
            if (state.error != null) {
                Text(state.error, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp), color = AppTheme.current.colors.status.failed)
            }
        }
    }
}

private fun repoStateText(state: RepoState) = when (state) {
    RepoState.Checking -> "Checking whether the repo is still there…"
    RepoState.Exists -> "The repo still exists. This button works once it is deleted."
    RepoState.Gone -> "The repo is gone."
    RepoState.Unknown -> "Could not check whether the repo exists. Come back to this page to try again."
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        RemoveAppPageContent(
            state = RemoveAppUiState(repo = "LukeNeedham/FlagTutor", signedIn = true, repoState = RepoState.Exists),
            onCleanUp = {},
            onOpenSettings = {},
            onBack = {},
        )
    }
}
