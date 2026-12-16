package com.lukeneedham.apphub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.domain.CiStatus
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.DownloadState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lukeneedham.apphub.ui.theme.AppTheme
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PullRequestPageContent(
    repo: String,
    number: Int,
    state: PullRequestUiState,
    onRefresh: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpen: () -> Unit,
    onMerge: () -> Unit,
    onBack: () -> Unit,
) {
    val background = AppTheme.colors.background
    val uriHandler = LocalUriHandler.current
    var confirmingMerge by remember { mutableStateOf(false) }
    if (confirmingMerge) {
        AlertDialog(
            onDismissRequest = { confirmingMerge = false },
            title = { Text("Merge #$number?") },
            text = { Text("This squash merges the pull request into ${repo.substringAfter('/')}.") },
            confirmButton = { TextButton(onClick = { confirmingMerge = false; onMerge() }) { Text("Merge") } },
            dismissButton = { TextButton(onClick = { confirmingMerge = false }) { Text("Cancel") } },
        )
    }
    Scaffold(
        containerColor = background,
        topBar = {
            TopAppBar(
                title = { Text("${repo.substringAfter('/')} #$number", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                },
                actions = { PageDebugButton("PullRequestPage") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = background, scrolledContainerColor = background),
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (state.error != null) ErrorCard(state.error, onRetry = onRefresh)
                val item = state.item
                if (item == null) {
                    Text(
                        when {
                            state.notFound -> "This pull request is not open any more. It may have been merged or closed."
                            state.isLoading -> "Loading…"
                            else -> "Could not find this pull request."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppTheme.colors.textSecondary,
                    )
                    OutlinedButton(onClick = { uriHandler.openUri("https://github.com/$repo/pull/$number") }) { Text("Open on GitHub") }
                    return@Column
                }

                val pr = item.pr

                Text(pr.title, style = MaterialTheme.typography.headlineSmall)
                Text(
                    "#${pr.number} · ${pr.author}" + if (pr.isDraft) " · draft" else "",
                    style = MaterialTheme.typography.labelLarge,
                    color = AppTheme.colors.textSecondary,
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    PullRequestStatus(item, onDownload = onDownload, onCancel = onCancelDownload, onInstall = onInstall, onOpen = onOpen)
                    Spacer(Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (pr.webUrl != null) {
                            CircleIconButton(
                                icon = R.drawable.ic_globe,
                                description = "Open web deployment",
                                onClick = { uriHandler.openUri(pr.webUrl) },
                                size = 36.dp,
                            )
                        }
                        if (pr.sessionUrl != null) {
                            CircleIconButton(
                                icon = R.drawable.ic_claude,
                                description = "Open Claude session",
                                onClick = { uriHandler.openUri(pr.sessionUrl) },
                                size = 36.dp,
                            )
                        }
                        CircleIconButton(
                            icon = R.drawable.ic_pull_request,
                            description = "Open pull request on GitHub",
                            onClick = { uriHandler.openUri(pr.url) },
                            size = 36.dp,
                        )
                    }
                }

                (item.download as? DownloadState.Failed)?.let { failed ->
                    Text(
                        "Download failed: ${failed.message}",
                        style = MaterialTheme.typography.labelMedium,
                        color = AppTheme.colors.failed,
                    )
                }

                if (state.merged) {
                    Text("Merged", style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textSecondary)
                } else {
                    CiOrMerge(
                        state,
                        pr.isDraft,
                        onMerge = { confirmingMerge = true },
                        onOpenChecks = { uriHandler.openUri("${pr.url}/checks") },
                        onRefresh = onRefresh,
                    )
                }
                if (state.mergeError != null) {
                    Text(state.mergeError, style = MaterialTheme.typography.labelMedium, color = AppTheme.colors.failed)
                }

                if (pr.previewChanges.isNotEmpty()) {
                    HorizontalDivider(color = AppTheme.colors.border)
                    PreviewChangesSection(pr.previewChanges)
                }

                HorizontalDivider(color = AppTheme.colors.border)
                Text("Description", style = MaterialTheme.typography.titleMedium)
                if (pr.description != null) {
                    SelectionContainer(Modifier.fillMaxWidth()) {
                        Text(pr.description, style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    Text(
                        "No description",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppTheme.colors.textSecondary,
                    )
                }
            }
        }
    }
}

/** For Android Studio while building the page: still loading. */
@Preview
@Composable
private fun Preview() {
    AppTheme {
        PullRequestPageContent(
            repo = "LukeNeedham/FlagTutor",
            number = 12,
            state = PullRequestUiState(),
            onRefresh = {},
            onDownload = {},
            onCancelDownload = {},
            onInstall = {},
            onOpen = {},
            onMerge = {},
            onBack = {},
        )
    }
}

/** The merge button once CI passed; before that, a small indicator of what CI is doing, which opens the checks (or reloads, when CI could not be read). */
@Composable
private fun CiOrMerge(state: PullRequestUiState, isDraft: Boolean, onMerge: () -> Unit, onOpenChecks: () -> Unit, onRefresh: () -> Unit) {
    when (val ci = state.ci) {
        CiStatus.Passed -> {
            Button(
                onClick = onMerge,
                enabled = !state.isMerging && !isDraft,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (state.isMerging) "Merging…" else "Merge") }
            if (isDraft) {
                Text(
                    "A draft cannot be merged. Mark it ready for review first.",
                    style = MaterialTheme.typography.labelMedium,
                    color = AppTheme.colors.textSecondary,
                )
            }
        }
        CiStatus.Checking -> CiIndicator("Checking", AppTheme.colors.building, onClick = onOpenChecks) {
            CircularProgressIndicator(color = AppTheme.colors.building, strokeWidth = 3.dp, modifier = Modifier.size(CI_SIZE))
        }
        is CiStatus.Running -> CiIndicator("Running", AppTheme.colors.building, onClick = onOpenChecks) {
            CircularProgressIndicator(
                progress = { if (ci.total == 0) 0f else ci.done.toFloat() / ci.total },
                color = AppTheme.colors.building,
                trackColor = AppTheme.colors.border,
                strokeWidth = 3.dp,
                modifier = Modifier.size(CI_SIZE),
            )
            Text("${ci.done}/${ci.total}", fontSize = 9.sp, color = AppTheme.colors.building, fontWeight = FontWeight.Bold)
        }
        is CiStatus.Failed -> CiIndicator("Failed", AppTheme.colors.failed, onClick = onOpenChecks) {
            CiIcon(R.drawable.ic_close, AppTheme.colors.failed)
        }
        is CiStatus.Unknown -> CiIndicator("Unknown", AppTheme.colors.idle, onClick = onRefresh) {
            CiIcon(R.drawable.ic_refresh, AppTheme.colors.idle)
        }
    }
}

private val CI_SIZE = 36.dp

/** A round [content] of [CI_SIZE] and one word, [label], in [color]. */
@Composable
private fun CiIndicator(label: String, color: Color, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = "Open the checks", onClick = onClick).padding(end = 8.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(CI_SIZE), content = content)
        Text("CI · $label", style = MaterialTheme.typography.titleSmall, color = color)
    }
}

/** A filled circle in [color] with [icon] in white. */
@Composable
private fun CiIcon(icon: Int, color: Color) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(CI_SIZE).clip(CircleShape).background(color)) {
        Icon(painterResource(icon), contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}
