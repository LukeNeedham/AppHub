package com.lukeneedham.apphub.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.NewAppCreation
import com.lukeneedham.apphub.domain.NewAppProgress
import com.lukeneedham.apphub.domain.NewAppStack
import com.lukeneedham.apphub.domain.newAppPackage
import com.lukeneedham.apphub.domain.newClaudeSessionUrl
import com.lukeneedham.apphub.domain.repoUrl
import com.lukeneedham.apphub.ui.theme.AppTheme

private const val CLAUDE_APP_ACCESS_URL = "https://github.com/apps/claude/installations/select_target"
private const val VERCEL_NEW_PROJECT_URL = "https://vercel.com/new"

/** The progress of the creation of one project, step by step. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NewAppProgressPageContent(
    state: NewAppProgressUiState,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    val background = AppTheme.current.colors.background
    Scaffold(
        containerColor = background,
        topBar = {
            TopAppBar(
                title = { Text(state.name, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = background, scrolledContainerColor = background),
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val creation = state.creation
            if (creation == null) {
                Text(
                    "This project is not being created any more: the app forgets them when it restarts.",
                    style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
                    color = AppTheme.current.colors.text.secondary,
                )
            } else {
                Steps(creation)
                ProgressCard(creation, onRetry)
            }
        }
    }
}

/** The steps of the creation, each marked as done, running or still to come. */
@Composable
private fun Steps(creation: NewAppCreation) {
    val reached = when (creation.progress) {
        NewAppProgress.CreatingRepo -> 0
        NewAppProgress.Starting -> 1
        NewAppProgress.Waiting -> 2
        is NewAppProgress.Running -> 3
        is NewAppProgress.Done, is NewAppProgress.Failed -> 4
    }
    val labels = listOf("Create the repo", "Start its setup", "Wait for the run to appear", "Set the project up")
    NewAppCard {
        labels.forEachIndexed { index, label ->
            val mark = when {
                index < reached -> "✓"
                index == reached && !creation.isFailed -> "…"
                index == reached -> "✕"
                else -> "·"
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(mark, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp), color = AppTheme.current.colors.text.secondary)
                Text(label, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp))
            }
        }
    }
}

@Composable
private fun ProgressCard(creation: NewAppCreation, onRetry: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val progress = creation.progress
    NewAppCard {
        when {
            creation.error != null -> {
                Text("Could not create the project", style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp), color = AppTheme.current.colors.status.failed)
                Text(creation.error, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp), color = AppTheme.current.colors.text.secondary)
                Button(onClick = onRetry, shape = CircleShape) { Text("Try again") }
            }
            progress is NewAppProgress.Failed -> {
                Text("The run failed", style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp), color = AppTheme.current.colors.status.failed)
                Text(
                    "Its log says what stopped. Trying again starts the setup of the repo that exists with a new run.",
                    style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
                    color = AppTheme.current.colors.text.secondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = onRetry, shape = CircleShape) { Text("Try again") }
                    OutlinedButton(onClick = { uriHandler.openUri(progress.runUrl) }, shape = CircleShape) { Text("Open the run") }
                }
            }
            progress is NewAppProgress.Done -> {
                Text("Created ${progress.repo}", style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp), color = AppTheme.current.colors.status.installed)
                Text(
                    doneText(progress.repo, creation.stack),
                    style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
                    color = AppTheme.current.colors.text.secondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { uriHandler.openUri(repoUrl(progress.repo)) }, shape = CircleShape) { Text("Open repo") }
                    OutlinedButton(onClick = { uriHandler.openUri(newClaudeSessionUrl(progress.repo)) }, shape = CircleShape) {
                        Text("Claude")
                    }
                }
                TextButton(onClick = { uriHandler.openUri(CLAUDE_APP_ACCESS_URL) }) { Text("Claude app access") }
                if (creation.stack.isOnVercel) {
                    TextButton(onClick = { uriHandler.openUri(VERCEL_NEW_PROJECT_URL) }) { Text("Vercel") }
                }
            }
            else -> {
                Working(
                    when (progress) {
                        NewAppProgress.CreatingRepo -> "Creating the repo…"
                        NewAppProgress.Starting -> "Repo made. Starting its setup…"
                        NewAppProgress.Waiting -> "Started. Waiting for the run to appear…"
                        else -> "Creating the project…"
                    },
                )
                if (progress is NewAppProgress.Running) {
                    TextButton(onClick = { uriHandler.openUri(progress.runUrl) }) { Text("Watch the run") }
                }
            }
        }
    }
}

/** What is left to do once [repo] is created, which depends on its [stack]. */
private fun doneText(repo: String, stack: NewAppStack): String {
    val claudeAccess = "Give the Claude GitHub App access to the repo, unless its installation covers all repositories, then start a session on it."
    return when (stack) {
        NewAppStack.NextJs, NewAppStack.WebToy ->
            "The run's summary says whether the site was set up on Vercel. If it says that was skipped, connect the repo on Vercel " +
                "and turn Deployment Protection off for previews. $claudeAccess"
        NewAppStack.Kmp, NewAppStack.Webview -> "The package is ${newAppPackage(repo.substringAfter('/'))}. $claudeAccess"
    }
}

@Composable
private fun Working(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = AppTheme.current.colors.status.building)
        Text(text, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp), fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun NewAppCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = AppTheme.current.colors.card,
        border = BorderStroke(1.dp, AppTheme.current.colors.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        NewAppProgressPageContent(
            state = NewAppProgressUiState(
                "LyricTutor",
                NewAppCreation("LyricTutor", NewAppStack.Kmp, false, NewAppProgress.Running("https://github.com/LukeNeedham/ci-workflows/actions/runs/1")),
            ),
            onRetry = {},
            onBack = {},
        )
    }
}

@Preview
@Composable
private fun PreviewFailed() {
    AppTheme {
        NewAppProgressPageContent(
            state = NewAppProgressUiState(
                "LyricTutor",
                NewAppCreation("LyricTutor", NewAppStack.Kmp, false, NewAppProgress.Starting, error = "The repo was created, but its setup could not be started."),
            ),
            onRetry = {},
            onBack = {},
        )
    }
}
