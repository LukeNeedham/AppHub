package com.lukeneedham.apphub.ui

import androidx.compose.foundation.layout.Arrangement
import coil3.compose.AsyncImage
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.Surface
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.domain.CiStatus
import com.lukeneedham.apphub.domain.FeedbackNote
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.lukeneedham.apphub.domain.PullRequestDemo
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
    onTestStepChecked: (step: String, done: Boolean) -> Unit,
    loadNoteImage: suspend (FeedbackNote, String) -> ByteArray? = { _, _ -> null },
    onNoteSelectedChange: (key: String, selected: Boolean) -> Unit = { _, _ -> },
    onEditNote: (key: String, text: String) -> Unit = { _, _ -> },
    onDeleteNote: (key: String) -> Unit = {},
    onBack: () -> Unit,
    onOpenDemo: (index: Int, startMillis: Long) -> Unit = { _, _ -> },
    onOpenDemoTest: (test: String) -> Unit = {},
    sendSlot: @Composable (selected: List<FeedbackNote>) -> Unit = {},
    demoVideo: @Composable (clip: PullRequestDemo, autoplay: Boolean, onFullScreen: (startMillis: Long) -> Unit, onOpenTest: (() -> Unit)?, modifier: Modifier) -> Unit = { _, _, _, _, _ -> },
) {
    var selectedDemo by rememberSaveable { mutableStateOf<Int?>(null) }
    val background = AppTheme.current.colors.background
    val uriHandler = LocalUriHandler.current
    var confirmingMerge by remember { mutableStateOf(false) }
    var openPreview by rememberSaveable { mutableStateOf<Pair<Int, Int>?>(null) }
    if (confirmingMerge) {
        AlertDialog(
            onDismissRequest = { confirmingMerge = false },
            title = { Text("Merge #$number?") },
            text = { Text("This squash merges the pull request into ${repo.substringAfter('/')}.") },
            confirmButton = { TextButton(onClick = { confirmingMerge = false; onMerge() }) { Text("Merge") } },
            dismissButton = { TextButton(onClick = { confirmingMerge = false }) { Text("Cancel") } },
        )
    }
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // The app's icon, just left of its name
                        AsyncImage(
                            model = freshIconRequest(repo),
                            contentDescription = null,
                            modifier = Modifier.size(32.dp).clip(CircleShape),
                        )
                        Text("${repo.substringAfter('/')} #$number", fontWeight = FontWeight.Bold)
                    }
                },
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
                            state.notFound -> "This pull request could not be found."
                            state.isLoading -> "Loading…"
                            else -> "Could not find this pull request."
                        },
                        style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
                        color = AppTheme.current.colors.text.secondary,
                    )
                    OutlinedButton(onClick = { uriHandler.openUri("https://github.com/$repo/pull/$number") }) { Text("Open on GitHub") }
                    return@Column
                }

                val pr = item.pr

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(pr.title, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 24.sp, lineHeight = 32.sp), modifier = Modifier.weight(1f, fill = false))
                    if (pr.autoMerge) AutoMergeIcon(size = 22.dp)
                    if (pr.libraryPreview) LibraryPreviewIcon(size = 22.dp)
                }
                Text(
                    "#${pr.number} · ${pr.author}" + if (pr.isDraft) " · draft" else "",
                    style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp),
                    color = AppTheme.current.colors.text.secondary,
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!state.merged && !state.closed) {
                        PullRequestStatus(item, onDownload = onDownload, onCancel = onCancelDownload, onInstall = onInstall, onOpen = onOpen)
                    }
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
                        style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
                        color = AppTheme.current.colors.status.failed,
                    )
                }

                if (state.merged) {
                    StatusBar(AppTheme.current.colors.status.installed, onClick = null) {
                        Icon(painterResource(R.drawable.ic_pull_request), contentDescription = null, modifier = Modifier.size(18.dp), tint = it)
                        Text("Merged")
                    }
                } else if (state.closed) {
                    StatusBar(AppTheme.current.colors.status.idle, onClick = null) {
                        Icon(painterResource(R.drawable.ic_close), contentDescription = null, modifier = Modifier.size(18.dp), tint = it)
                        Text("Closed")
                    }
                    OutlinedButton(onClick = { uriHandler.openUri(pr.url) }, modifier = Modifier.fillMaxWidth()) { Text("Open on GitHub") }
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
                    Text(state.mergeError, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp), color = AppTheme.current.colors.status.failed)
                }

                if (state.testSteps.isNotEmpty()) {
                    HorizontalDivider(color = AppTheme.current.colors.border)
                    TestStepsSection(state.testSteps, onTestStepChecked)
                }

                if (!state.demos.isEmpty) {
                    HorizontalDivider(color = AppTheme.current.colors.border)
                    DemosSection(
                        demos = state.demos,
                        // The first demo is in the player from the start, loaded but not playing: nothing plays until the tester presses play or picks one
                        selectedIndex = selectedDemo ?: 0,
                        onSelect = { selectedDemo = it },
                        // One player for the page: the demo picked in the list is the one in it
                        player = { clip, modifier ->
                            val openTest = clip.test.takeIf { it.isNotEmpty() }?.let { test -> { onOpenDemoTest(test) } }
                            demoVideo(clip, selectedDemo != null, { startMillis -> onOpenDemo(selectedDemo ?: 0, startMillis) }, openTest, modifier)
                        },
                    )
                }

                if (state.feedbackNotes.items.isNotEmpty()) {
                    HorizontalDivider(color = AppTheme.current.colors.border)
                    FeedbackNotesSection(
                        state = state.feedbackNotes,
                        loadImage = loadNoteImage,
                        onSelectedChange = onNoteSelectedChange,
                        onEdit = onEditNote,
                        onDelete = onDeleteNote,
                        sendSlot = sendSlot,
                    )
                }

                if (pr.previewChanges.isNotEmpty()) {
                    HorizontalDivider(color = AppTheme.current.colors.border)
                    PreviewChangesSection(pr.previewChanges, onOpen = { index, page -> openPreview = index to page })
                }

                HorizontalDivider(color = AppTheme.current.colors.border)
                Text("Description", style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp))
                if (pr.description != null) {
                    SelectionContainer(Modifier.fillMaxWidth()) {
                        MarkdownText(pr.description, Modifier.fillMaxWidth())
                    }
                } else {
                    Text(
                        "No description",
                        style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
                        color = AppTheme.current.colors.text.secondary,
                    )
                }
            }
        }
    }
    openPreview?.let { (index, page) ->
        PreviewChangesViewer(state.item?.pr?.previewChanges.orEmpty(), index, page, onDismiss = { openPreview = null })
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
            onTestStepChecked = { _, _ -> },
            onBack = {},
        )
    }
}

/**
 * One full-width control of one size and shape in every state, styled like the status pill of Home (docs/status-colors.md):
 * the merge button once CI passed (green), before that what CI is doing (blue running, red broken, grey unknown). Never a solid fill: see docs/style-guide.md.
 */
@Composable
private fun CiOrMerge(state: PullRequestUiState, isDraft: Boolean, onMerge: () -> Unit, onOpenChecks: () -> Unit, onRefresh: () -> Unit) {
    val colors = AppTheme.current.colors
    when (val ci = state.ci) {
        CiStatus.Passed -> when {
            state.isMerging -> StatusBar(colors.status.installed, onClick = null) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.5.dp, color = it)
                Text("Merging")
            }
            isDraft -> StatusBar(colors.status.idle, onClick = null) { Text("Draft") }
            else -> StatusBar(colors.status.installed, onClick = onMerge) { Text("Merge") }
        }
        CiStatus.Checking -> StatusBar(colors.status.building, onClick = onOpenChecks) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.5.dp, color = it)
            Text("CI")
        }
        is CiStatus.Running -> StatusBar(colors.status.building, onClick = onOpenChecks) {
            CircularProgressIndicator(
                progress = { if (ci.total == 0) 0f else ci.done.toFloat() / ci.total },
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.5.dp,
                color = it,
            )
            Text("CI  ${ci.done}/${ci.total}")
        }
        is CiStatus.Failed -> StatusBar(colors.status.failed, onClick = onOpenChecks) {
            Icon(painterResource(R.drawable.ic_close), contentDescription = null, modifier = Modifier.size(18.dp), tint = it)
            Text("CI  ${ci.names.size} failed")
        }
        is CiStatus.Unknown -> StatusBar(colors.status.idle, onClick = onRefresh) {
            Icon(painterResource(R.drawable.ic_refresh), contentDescription = null, modifier = Modifier.size(18.dp), tint = it)
            Text("CI")
        }
    }
}

/**
 * The shared body: [color] on a faint tint of itself with a border, as the pill of Home (docs/style-guide.md). [content] gets the
 * colour to draw its icon in, and its text takes it too.
 */
@Composable
private fun StatusBar(color: Color, onClick: (() -> Unit)?, content: @Composable RowScope.(Color) -> Unit) {
    // The pale status colours do not read as text on their own tint in light mode, so the text takes a darker shade
    val tone = if (isSystemInDarkTheme()) color else lerp(color, Color.Black, 0.3f)
    val shape = RoundedCornerShape(12.dp)
    val modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    val body: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalContentColor provides tone) {
                ProvideTextStyle(TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp).copy(fontWeight = FontWeight.SemiBold)) { content(tone) }
            }
        }
    }
    val container = color.copy(alpha = 0.14f)
    val border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = shape, color = container, border = border, content = body)
    } else {
        Surface(modifier = modifier, shape = shape, color = container, border = border, content = body)
    }
}
