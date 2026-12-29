package com.lukeneedham.apphub.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.DragInteraction
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import com.lukeneedham.apphub.domain.matchingRepos
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.text.TextStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.lukeneedham.apphub.R
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import com.lukeneedham.apphub.domain.ApkBuild
import com.lukeneedham.apphub.domain.DownloadState
import com.lukeneedham.apphub.domain.InstallStatus
import com.lukeneedham.apphub.domain.MainBuildItem
import com.lukeneedham.apphub.domain.MainPhase
import com.lukeneedham.apphub.domain.PullRequest
import com.lukeneedham.apphub.domain.PullRequestRef
import com.lukeneedham.apphub.domain.WebsitePreview
import com.lukeneedham.apphub.domain.ageText
import com.lukeneedham.apphub.domain.formatTimestamp
import com.lukeneedham.apphub.data.AppIconRequest
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lukeneedham.apphub.ui.theme.AppThemeValues
import com.lukeneedham.apphub.ui.theme.AppTheme
import org.koin.compose.viewmodel.koinViewModel

/** What the main build row of a repo can do; each takes the repo `owner/name`. */
data class MainBuildActions(
    val download: (String) -> Unit,
    val cancelDownload: (String) -> Unit,
    val install: (String) -> Unit,
    val open: (String) -> Unit,
)

/**
 * The one page of the app: the icon slider of the projects above a pager with one page per project, which
 * [appPage] draws. Swiping the pager and the slider both change the selected project.
 *
 * @param initialRepo the project to show first (from a link), or null for the first.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun HomePageContent(
    state: HomeUiState,
    initialRepo: String?,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAllWishlists: () -> Unit,
    onDeleteRepo: (String) -> Unit,
    appPage: @Composable (repo: String, onOpenMore: () -> Unit) -> Unit,
    newAppPage: @Composable () -> Unit,
    startSearching: Boolean = false,
    startQuery: String = "",
    startTypes: Set<String> = emptySet(),
) {
    val background = AppTheme.current.colors.background
    val repos = state.repos.map { it.repo }
    val pagerState = rememberPagerState(initialPage = repos.indexOf(initialRepo).coerceAtLeast(0)) { repos.size + 1 }
    val scope = rememberCoroutineScope()
    var jumping by remember { mutableStateOf(false) }
    var jumpId by remember { mutableIntStateOf(0) }
    // The projects may load after the page opens: go to the linked one once it is there, once only
    var linkShown by rememberSaveable(initialRepo) { mutableStateOf(false) }
    // Until the linked project is shown, the row and the pager wait (empty), so they never flash the first project on the way
    val ready = initialRepo == null || linkShown || !state.isLoading
    LaunchedEffect(initialRepo, repos) {
        val index = repos.indexOf(initialRepo)
        if (!linkShown && index >= 0) {
            linkShown = true
            pagerState.scrollToPage(index)
        }
    }
    val selectedIndex = pagerState.currentPage.coerceIn(0, repos.size)
    // The app whose options sheet is open
    var optionsRepo by rememberSaveable { mutableStateOf<String?>(null) }
    // Search mode: the row shows only the apps matching the query, and everything under it is hidden
    var searching by rememberSaveable { mutableStateOf(startSearching) }
    var query by rememberSaveable { mutableStateOf(startQuery) }
    // The types picked under the search box; none picked means every type
    var pickedTypes by rememberSaveable { mutableStateOf(startTypes) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    fun endSearch() {
        searching = false
        query = ""
        pickedTypes = emptySet()
        focusManager.clearFocus()
        keyboard?.hide()
    }
    BackHandler(enabled = searching) { endSearch() }
    // Closing the keyboard by hand leaves search mode too; only once it has been shown, as it takes a moment to open
    // The animation target, not the current height: it is empty as soon as the keyboard starts to close, not when it has finished
    val imeVisible = WindowInsets.imeAnimationTarget.getBottom(LocalDensity.current) > 0
    var imeWasShown by remember { mutableStateOf(false) }
    LaunchedEffect(searching, imeVisible) {
        if (!searching) {
            imeWasShown = false
        } else if (imeVisible) {
            imeWasShown = true
        } else if (imeWasShown) {
            endSearch()
        }
    }
    // The project picked in a search, until the list has moved to it: the row is already centred on it and must not follow the old selection meanwhile
    var pendingPick by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(selectedIndex, pendingPick) {
        if (pendingPick == selectedIndex) pendingPick = null
    }
    val stackOfRepo = state.repos.associate { it.repo to it.stack }
    val typesPresent = stackOfRepo.values.filterNotNull().distinct().sorted()
    val shownRepos = if (searching) {
        matchingRepos(repos, query).filter { pickedTypes.isEmpty() || stackOfRepo[it] in pickedTypes }
    } else {
        repos
    }
    optionsRepo?.let { repo ->
        ModalBottomSheet(onDismissRequest = { optionsRepo = null }, containerColor = AppTheme.current.colors.card) {
            Text(
                repo.substringAfter('/'),
                style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        optionsRepo = null
                        onDeleteRepo(repo)
                    }
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = null, tint = AppTheme.current.colors.status.failed)
                Text("Delete repo", color = AppTheme.current.colors.status.failed)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    Scaffold(
        containerColor = background,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("AppHub", fontWeight = FontWeight.Bold) },
                    actions = {
                        if (!searching) {
                            IconButton(onClick = { searching = true }) {
                                Icon(painterResource(R.drawable.ic_search), contentDescription = "Search apps")
                            }
                        }
                        IconButton(onClick = onOpenAllWishlists) {
                            Icon(painterResource(R.drawable.ic_wishlist), contentDescription = "All wishlists")
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(painterResource(R.drawable.ic_settings), contentDescription = "Settings")
                        }
                        PageDebugButton("HomePage")
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = background,
                        scrolledContainerColor = background,
                    ),
                )
                if (!ready) Spacer(Modifier.height(80.dp)) else RepoNavigation(
                    repos = shownRepos,
                    prCounts = shownRepos.map { repo -> state.repos.firstOrNull { it.repo == repo }?.pullRequests?.size ?: 0 },
                    searching = searching,
                    selectedIndex = if (searching) -1 else pendingPick ?: selectedIndex,
                    // The row has already settled on the project it jumps to, so it ignores the pager passing the ones between
                    followList = !jumping,
                    onSelect = { index ->
                        if (searching) {
                            // Picking a match ends the search, closes the keyboard and shows that app
                            val target = repos.indexOf(shownRepos.getOrNull(index))
                            if (target >= 0) pendingPick = target
                            endSearch()
                            if (target >= 0) scope.launch { pagerState.scrollToPage(target) }
                        } else {
                            val id = ++jumpId
                            scope.launch {
                                jumping = true
                                try {
                                    pagerState.animateScrollToPage(index)
                                } finally {
                                    // A later jump has taken over if the id moved on
                                    if (id == jumpId) jumping = false
                                }
                            }
                        }
                    },
                )
                if (searching) {
                    SearchBox(
                        query = query,
                        onQueryChange = { query = it },
                        types = typesPresent,
                        pickedTypes = pickedTypes,
                        onToggleType = { type -> pickedTypes = if (type in pickedTypes) pickedTypes - type else pickedTypes + type },
                        onClose = ::endSearch,
                    )
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // With no project yet, a failed load is shown here, above the page that creates one
            if (repos.isEmpty() && state.error != null) {
                Box(Modifier.padding(16.dp)) { ErrorCard(state.error, onRetry = onRefresh) }
            }
            if (!searching && ready) HorizontalPager(
                state = pagerState,
                // The page count can shrink before this composition has the shorter list: never index past it
                key = { repos.getOrNull(it) ?: if (it == repos.size) NewAppKey else "extra-$it" },
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val repo = repos.getOrNull(page)
                if (repo != null) {
                    appPage(repo) { optionsRepo = repo }
                } else {
                    newAppPage()
                }
            }
        }
    }
}

/** The index of the item whose middle is nearest to the middle of the row, or null while nothing is shown. */
private fun LazyListState.centredIndex(): Int? {
    val info = layoutInfo
    val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2
    return info.visibleItemsInfo.minByOrNull { kotlin.math.abs(it.offset + it.size / 2 - middle) }?.index
}

/**
 * A pinned row of round app icons, one per project. The selected one, which is the project at the top of the list,
 * is centred and a little bigger. Scrolling the row snaps the nearest icon to the centre and selects it; a tap
 * centres that icon and selects it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RepoNavigation(repos: List<String>, prCounts: List<Int>, searching: Boolean, selectedIndex: Int, followList: Boolean, onSelect: (Int) -> Unit) {
    val rowState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val itemSize = 44.dp
    val rowVerticalPadding = 12.dp
    val gap = 14.dp
    val gapPx = with(LocalDensity.current) { gap.toPx() }
    var touched by remember { mutableStateOf(false) }
    var userScroll by remember { mutableStateOf(false) }
    // This effect outlives the compositions that start it: it must call the latest handler, which maps an index of the row as it is now
    val currentOnSelect by rememberUpdatedState(onSelect)

    LaunchedEffect(rowState) {
        rowState.interactionSource.interactions.collect {
            when (it) {
                is DragInteraction.Start -> touched = true
                // A touch that never moved the row leaves nothing to settle
                is DragInteraction.Stop, is DragInteraction.Cancel -> if (!rowState.isScrollInProgress) touched = false
                else -> Unit
            }
        }
    }
    // The list only follows once the user's scroll has settled with the finger up: the centred icon is then the one selected
    LaunchedEffect(rowState) {
        snapshotFlow { rowState.isScrollInProgress }.collect { scrolling ->
            if (scrolling) {
                userScroll = touched
                touched = false
            } else if (userScroll) {
                userScroll = false
                val centred = rowState.centredIndex()
                // Even when it is the selected one already: at the top of the list the first project counts as selected
                // while the summary above it is still showing, and selecting it scrolls the project itself to the top.
                // While searching, the centred match is picked the same way, and that ends the search
                if (centred != null) currentOnSelect(centred)
            }
        }
    }
    // The list scrolling to another project moves the row to its icon
    var placed by remember { mutableStateOf(false) }
    LaunchedEffect(selectedIndex, repos.size, searching) {
        if (selectedIndex >= 0 && followList && !userScroll && !rowState.isScrollInProgress) {
            // The first placement is a jump, not a scroll through the apps in between
            if (placed) rowState.animateScrollToItem(selectedIndex) else rowState.scrollToItem(selectedIndex)
            placed = true
        }
    }

    // The row keeps this height with no icon in it, so what is under it does not move when a search finds nothing
    BoxWithConstraints(Modifier.fillMaxWidth().height(itemSize + rowVerticalPadding * 2)) {
        // Padding of half the free width lets the first and the last icon reach the centre
        val edge = (maxWidth - itemSize) / 2
        if (searching && repos.isEmpty()) NoResults(Modifier.fillMaxSize()) else LazyRow(
            state = rowState,
            modifier = Modifier.fillMaxWidth(),
            flingBehavior = rememberSnapFlingBehavior(rowState, SnapPosition.Center),
            contentPadding = PaddingValues(horizontal = edge, vertical = rowVerticalPadding),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(if (searching) repos else repos + NewAppKey, key = { _, repo -> repo }) { index, repo ->
                val isNew = repo == NewAppKey
                val name = if (isNew) "New project" else repo.substringAfter('/')
                val count = prCounts.getOrElse(index) { 0 }
                Box(
                    modifier = Modifier
                        .size(itemSize)
                        .graphicsLayer {
                            // Grows as the icon nears the centre, so the one under selection is clear while the row is still moving
                            val info = rowState.layoutInfo
                            val item = info.visibleItemsInfo.firstOrNull { it.index == index }
                            val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                            val distance = if (item == null) 1f else kotlin.math.abs(item.offset + item.size / 2f - middle) / (item.size + gapPx)
                            val scale = 1.3f - 0.45f * distance.coerceIn(0f, 1f)
                            scaleX = scale
                            scaleY = scale
                        },
                ) {
                    Surface(
                        onClick = {
                            if (searching) {
                                // The picked icon is first centred in the matches: the whole row then comes back around it in the same place, so nothing moves
                                scope.launch {
                                    rowState.animateScrollToItem(index)
                                    onSelect(index)
                                }
                            } else {
                                scope.launch { rowState.animateScrollToItem(index) }
                                onSelect(index)
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .semantics { contentDescription = if (isNew) "New project" else "Jump to $name" },
                        shape = CircleShape,
                        color = AppTheme.current.colors.card,
                        border = BorderStroke(1.dp, AppTheme.current.colors.border),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isNew) {
                                Icon(painterResource(R.drawable.ic_add), contentDescription = null, tint = AppTheme.current.colors.text.secondary)
                            } else {
                                // The initial shows for repos without an icon, and under the icon while it loads
                                Text(name.take(1).uppercase(), style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp), color = AppTheme.current.colors.text.secondary)
                                AsyncImage(
                                    model = freshIconRequest(repo),
                                    contentDescription = null,
                                    modifier = Modifier.padding(4.dp).fillMaxSize().clip(CircleShape),
                                )
                            }
                        }
                    }
                    if (count > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 5.dp, y = (-5).dp)
                                .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                count.toString(),
                                style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The key of the last item of the icon row, which is the page that creates a project; no repo is named so. */
private const val NewAppKey = "+new"

@Composable
internal fun ErrorCard(message: String, onRetry: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = AppTheme.current.colors.status.failed.copy(alpha = 0.12f),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(message, color = AppTheme.current.colors.status.failed, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp))
            TextButton(onClick = onRetry, contentPadding = PaddingValues(0.dp)) { Text("Try again") }
        }
    }
}

/**
 * One project: a header, and below it the links, the main build and the pull requests.
 */
@Composable
internal fun RepoCard(
    section: RepoSection,
    onDownload: (String) -> Unit,
    onCancelDownload: (String) -> Unit,
    onInstall: (String) -> Unit,
    onOpen: (String) -> Unit,
    mainBuild: MainBuildActions,
    onOpenPullRequest: (PullRequestRef) -> Unit,
    onOpenWishlist: () -> Unit,
    onOpenFeedbackNotes: () -> Unit,
    onOpenMore: () -> Unit,
) {
    // Two cards: the app (header, links and main build), and its pull requests
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = AppTheme.current.colors.card,
        border = BorderStroke(1.dp, AppTheme.current.colors.border),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Always takes its space, so names line up whether or not the repo has an icon. A website has none:
                // the initial shows for it, and under the icon while it loads (as in the jump bar)
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Text(
                        section.repo.substringAfter('/').take(1).uppercase(),
                        style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp),
                        color = AppTheme.current.colors.text.secondary,
                    )
                    AsyncImage(
                        model = freshIconRequest(section.repo),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        section.repo.substringAfter('/'),
                        style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Pill(
                    text = section.pullRequests.size.toString(),
                    color = if (section.pullRequests.isEmpty()) {
                        AppTheme.current.colors.text.secondary
                    } else {
                        AppTheme.current.colors.accent.background
                    },
                )
                Spacer(Modifier.width(4.dp))
            }
            run {
                Column {
                    val uriHandler = LocalUriHandler.current
                    HorizontalDivider(color = AppTheme.current.colors.border)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircleIconButton(
                            icon = R.drawable.ic_github,
                            description = "Open ${section.repo} on GitHub",
                            onClick = { uriHandler.openUri(section.url) },
                        )
                        CircleIconButton(
                            icon = R.drawable.ic_claude,
                            description = "Start a Claude session on ${section.repo}",
                            onClick = { uriHandler.openUri(section.claudeUrl) },
                        )
                        CircleIconButton(
                            icon = R.drawable.ic_wishlist,
                            description = "Wishlist of ${section.repo}",
                            onClick = onOpenWishlist,
                            badge = section.wishlistItems,
                        )
                        CircleIconButton(
                            icon = R.drawable.ic_feedback,
                            description = "Feedback notes of ${section.repo}",
                            onClick = onOpenFeedbackNotes,
                            badge = section.unsentNotes,
                        )
                        CircleIconButton(
                            icon = R.drawable.ic_more_vert,
                            description = "More options for ${section.repo}",
                            onClick = onOpenMore,
                        )
                    }
                    // The build of main has a row of its own: it does not fit beside the buttons
                    if (section.mainBuild != null || section.productionUrl != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (section.mainBuild != null) "Main" else "Production",
                                style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
                                fontWeight = FontWeight.Medium,
                                color = AppTheme.current.colors.text.secondary,
                            )
                            Spacer(Modifier.weight(1f))
                            section.mainBuild?.let { item ->
                                StatusControl(
                                    controlOf(item),
                                    onDownload = { mainBuild.download(item.repo) },
                                    onCancel = { mainBuild.cancelDownload(item.repo) },
                                    onInstall = { mainBuild.install(item.repo) },
                                    onOpen = { mainBuild.open(item.repo) },
                                    onOpenRun = { item.building?.url?.let(uriHandler::openUri) },
                                )
                            }
                            // A website has no APK: its pill opens the production deployment
                            section.productionUrl?.let { url ->
                                StatusControl(
                                    productionControl(AppTheme.current.colors),
                                    onDownload = {},
                                    onCancel = {},
                                    onInstall = {},
                                    onOpen = {},
                                    onOpenPreview = { uriHandler.openUri(url) },
                                )
                            }
                        }
                    }
                    section.mainBuild?.let { item -> MainBuildErrors(item) }
                }
            }
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = AppTheme.current.colors.card,
        border = BorderStroke(1.dp, AppTheme.current.colors.border),
    ) {
        Column {
            if (section.pullRequests.isEmpty()) {
                Text(
                    "No open pull requests",
                    style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
                    color = AppTheme.current.colors.text.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                )
            }
            section.pullRequests.forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider(color = AppTheme.current.colors.border)
                PullRequestRow(item, onDownload, onCancelDownload, onInstall, onOpen, onOpenPullRequest)
            }
        }
    }
    }
}

@Composable
private fun PullRequestRow(
    item: PullRequestItem,
    onDownload: (String) -> Unit,
    onCancelDownload: (String) -> Unit,
    onInstall: (String) -> Unit,
    onOpen: (String) -> Unit,
    onOpenPullRequest: (PullRequestRef) -> Unit,
) {
    val pr = item.pr
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // The whole upper section opens the page of the PR
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "Open the page of this pull request") { onOpenPullRequest(PullRequestRef(pr.repo, pr.number)) }
                .padding(top = 14.dp, bottom = 2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(pr.title, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (pr.autoMerge) AutoMergeIcon(size = 16.dp)
                    if (pr.libraryPreview) LibraryPreviewIcon(size = 16.dp)
            }
            Text(
                "#${pr.number} · ${pr.author}" + if (pr.isDraft) " · draft" else "",
                style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
                color = AppTheme.current.colors.text.secondary,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            PullRequestStatus(item, onDownload = { onDownload(pr.key) }, onCancel = { onCancelDownload(pr.key) }, onInstall = { onInstall(pr.key) }, onOpen = { onOpen(pr.key) })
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
    }
}

/** The failed download of the main build, under the row of buttons. */
@Composable
private fun MainBuildErrors(item: MainBuildItem) {
    val downloadFailed = item.download as? DownloadState.Failed ?: return
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            "Download failed: ${downloadFailed.message}",
            style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
            color = AppTheme.current.colors.status.failed,
        )
    }
}

/**
 * What a status pill says of the APK it is about: when it was built ([builtAtMillis], if known; [builtAtText] is the
 * absolute time as text when only that is known). The pill shows the age on its second line; a press on the text side
 * shows both times in a bottom sheet.
 */
internal data class ApkDetail(val builtAtMillis: Long?, val builtAtText: String?)

/** What a status says is only about an APK when there is one: not while it is only building, or after it failed. */
private fun Control.aboutApk(built: ApkDetail?): Control =
    if (built == null || text == "Building" || text == "Starting") this else copy(built = built)

/** The status pill of a PR, with a press on "Building" opening the run. */
@Composable
internal fun PullRequestStatus(
    item: PullRequestItem,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
    onOpen: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val pr = item.pr
    StatusControl(
        controlOf(item),
        onDownload = onDownload,
        onCancel = onCancel,
        onInstall = onInstall,
        onOpen = onOpen,
        onOpenRun = { pr.buildingRunUrl?.let(uriHandler::openUri) },
        onOpenPreview = { pr.webUrl?.let(uriHandler::openUri) },
    )
}

/**
 * The two lines of a status pill, each always laid out and exactly one line tall, ellipsized if it does not fit:
 *
 * 1. **status**: what state it is in ("Ready", "Stale build", "No build").
 * 2. **description**: what is most useful to know of that status: how old the APK is ("2 minutes old"), or how far a
 *    download is ("42%").
 *
 * The timestamps are not here but in the bottom sheet of the pill. With no APK there is no description, and the
 * status is centred in the height of the two lines.
 */
@Composable
private fun PillLines(
    status: String,
    statusColor: Color,
    apk: ApkDetail?,
    progressText: String?,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val descriptionSize = 11.sp
    val description = progressText ?: apk?.builtAtMillis?.let { ageText(it, rememberNowMillis(it)) }
    val statusSize = 13.sp
    val statusStyle = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp).copy(fontSize = statusSize, lineHeight = statusSize * 1.25f)
    val statusText = @Composable { text: String ->
        Text(text, style = statusStyle, color = statusColor, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    val alone = description == null
    Box(modifier, contentAlignment = Alignment.CenterStart) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            // Alone, the status is drawn over the line below, which then only gives the height
            statusText(if (alone) Blank else status)
            Text(
                description ?: Blank,
                style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp).copy(fontSize = descriptionSize, lineHeight = descriptionSize * 1.25f),
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (alone) statusText(status)
    }
}

/** An action listed in the bottom sheet of a pill: a press anywhere on its row runs it. */
private data class SheetAction(val icon: Int, val description: String, val onClick: () -> Unit)

/**
 * The bottom sheet of a pill: the status, what the description says, when the APK was built (as time ago and as the
 * time itself, when known), then every action of the pill with what it does.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PillSheet(
    status: String,
    description: String?,
    apk: ApkDetail?,
    actions: List<SheetAction>,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(status, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp))
            description?.let { Text(it, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium)) }
            apk?.builtAtMillis?.let { millis ->
                SheetRow("Built", ageText(millis, rememberNowMillis(millis)))
            }
            apk?.builtAtText?.let { SheetRow("Built at", it) }
            actions.forEach { action ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            action.onClick()
                        }
                        .border(1.dp, AppTheme.current.colors.border, RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(painterResource(action.icon), contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(action.description, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium))
                }
            }
        }
    }
}

@Composable
private fun SheetRow(label: String, value: String) {
    Column {
        Text(label, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp), color = AppTheme.current.colors.text.secondary)
        Text(value, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium))
    }
}

/** A no-break space: a line of text with nothing to show still takes the height of a line. */
private const val Blank = "\u00A0"

/** The current time, brought up to date every second while [sinceMillis] is under a minute ago (it counts seconds), else every half minute. */
// lint:ignore clock-in-composable: the clock is the point of this one, it keeps counting
@Composable
private fun rememberNowMillis(sinceMillis: Long?): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(sinceMillis) {
        while (true) {
            now = System.currentTimeMillis()
            delay(if (sinceMillis != null && now - sinceMillis < 60_000) 1_000 else 30_000)
        }
    }
    return now
}

/** The icon of [repo], from the memory or disk cache that [com.lukeneedham.apphub.data.AppIconPreloader] filled on the last fetch. */
@Composable
internal fun freshIconRequest(repo: String): ImageRequest {
    val context = LocalContext.current
    return remember(repo) { AppIconRequest.show(context, repo) }
}

/** A round outlined button holding just an icon. A [badge] above zero shows its count on the top right corner. */
@Composable
internal fun CircleIconButton(icon: Int, description: String, onClick: () -> Unit, size: Dp = 40.dp, badge: Int = 0) {
    Box(Modifier.size(size)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, AppTheme.current.colors.border),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painterResource(icon),
                    contentDescription = description,
                    modifier = Modifier.size(20.dp),
                    tint = AppTheme.current.colors.text.primary,
                )
            }
        }
        if (badge > 0) {
            CountBadge(badge, Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-6).dp))
        }
    }
}

/** A small rounded tag: [color] on a faint tint of itself. */
@Composable
private fun Pill(text: String, color: Color) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp), color = color, fontWeight = FontWeight.SemiBold)
    }
}

/** The status tag of a PR, with what presses on from here ([trailing]) at its end. */
internal data class Control(
    val text: String,
    val color: Color,
    val trailing: Trailing? = null,
    val built: ApkDetail? = null,
    /** A second action, next to [trailing]: with two actions only a press on an action's own icon runs it. */
    val secondary: Trailing.Action? = null,
    /** Shown on the second line in place of the age of the APK: how far a download is. */
    val progressText: String? = null,
)

internal enum class ActionKind { Download, Install, Open, OpenRun, OpenPreview }

/** What a press on a "Building" pill does: opens the run that builds the APK. */
private const val STALE_BUILD = "Stale build"


private val OpenRunAction = Trailing.Action(R.drawable.ic_open, "Open the build run on GitHub", ActionKind.OpenRun)
private val OpenPreviewAction = Trailing.Action(R.drawable.ic_open, "Open the preview", ActionKind.OpenPreview)
private val OpenProductionAction = Trailing.Action(R.drawable.ic_open, "Open the production website", ActionKind.OpenPreview)

/** The pill of a website's card, in the place of the main build of an app: its production deployment (docs/status-colors.md). */
internal fun productionControl(colors: AppThemeValues.Colors): Control = Control("Production", colors.action, OpenProductionAction)

/**
 * The pill of a website's PR, which has no APK: its preview instead (docs/status-colors.md). Null when the PR is not a website's,
 * or the CI has not commented on it yet.
 */
private fun websiteControl(website: WebsitePreview?, colors: AppThemeValues.Colors): Control? = when (website) {
    null -> null
    is WebsitePreview.Ready -> Control("Preview", colors.action, OpenPreviewAction)
    is WebsitePreview.NeedsLogin -> Control("Login needed", colors.status.failed, OpenPreviewAction)
    is WebsitePreview.NotReady -> Control("Building", colors.status.building)
}

internal sealed interface Trailing {
    /** A press on the tag downloads the APK, installs the one already downloaded, or opens the installed app ([kind]). */
    data class Action(val icon: Int, val description: String, val kind: ActionKind) : Trailing

    /** [fraction] is null while the size is not known. */
    data class Progress(val fraction: Float?) : Trailing
}

@Composable
internal fun controlOf(item: PullRequestItem): Control {
    val colors = AppTheme.current.colors
    val installed = item.install == InstallStatus.Installed
    val build = when (item.pr.apk) {
        null -> websiteControl(item.pr.website, colors) ?: Control("No build", colors.status.idle)
        is ApkBuild.InProgress -> Control("Building", colors.status.building, if (item.pr.buildingRunUrl != null) OpenRunAction else null)
        is ApkBuild.Failed -> Control("Build failed", colors.status.failed)
        is ApkBuild.Cancelled -> Control("Cancelled", colors.status.idle)
        is ApkBuild.Succeeded -> when (item.install) {
            InstallStatus.Installed -> Control("Installed", colors.status.installed)
            InstallStatus.DifferentBuild -> Control("Update ready", colors.action)
            InstallStatus.NotInstalled, InstallStatus.Unknown -> Control("Ready", colors.action)
        }
    }
    val target = item.pr.downloadableApk
    // The APK on offer lacks the latest commits, so what is on offer is the stale build, whatever the build says
    val isStale = target?.isStale == true
    val offered = if (isStale) Control(STALE_BUILD, colors.status.stale) else build
    val pr = item.pr
    val millis = pr.apkBuiltAtMillis
    val text = (pr.apk as? ApkBuild.Succeeded)?.builtAt
    val built = if (millis != null || text != null) ApkDetail(millis, millis?.let(::formatTimestamp) ?: text) else null
    val control = transferControl(item.download, build, offered, installed, hasApk = target != null, isStale = isStale, colors = colors)
        .aboutApk(built)
    // A stale build is installed by the first action; the second opens the run that is replacing it
    return if (control.text == STALE_BUILD && control.trailing is Trailing.Action && pr.buildingRunUrl != null) {
        control.copy(secondary = OpenRunAction)
    } else {
        control
    }
}

/** The status of the latest main build; see docs/status-colors.md. */
@Composable
internal fun controlOf(item: MainBuildItem): Control {
    val colors = AppTheme.current.colors
    val installed = item.install == InstallStatus.Installed
    val openRun = if (item.building?.url != null) OpenRunAction else null
    // The published APK is older than what is being built
    val isStale = item.building != null && item.apk != null
    val build = when {
        item.building != null -> Control("Building", colors.status.building, openRun)
        installed -> Control("Installed", colors.status.installed)
        item.install == InstallStatus.DifferentBuild -> Control("Update ready", colors.action)
        else -> Control("Ready", colors.action)
    }
    val offered = if (isStale) Control(STALE_BUILD, colors.status.stale) else build
    val built = item.apk?.let { apk -> ApkDetail(apk.builtAtMillis, apk.builtAtMillis?.let(::formatTimestamp)) }
    val control = transferControl(item.download, build, offered, installed, hasApk = item.apk != null, isStale = isStale, colors = colors)
        .aboutApk(built)
    // As for a PR: the first action takes the stale build, the second opens the run that is replacing it
    return if (control.text == STALE_BUILD && control.trailing is Trailing.Action && openRun != null) {
        control.copy(secondary = openRun)
    } else {
        control
    }
}

/** [build] with what a press does next, given the state of the download of the APK on offer ([offered]). */
private fun transferControl(
    download: DownloadState,
    build: Control,
    offered: Control,
    installed: Boolean,
    hasApk: Boolean,
    isStale: Boolean,
    colors: AppThemeValues.Colors,
): Control =
    when (download) {
        is DownloadState.Downloading -> {
            val total = download.total
            val done = if (total != null) "${(download.bytes * 100 / total).toInt()}%" else "${megabytes(download.bytes)} MB"
            Control("Downloading…", colors.status.building, Trailing.Progress(total?.let { download.bytes.toFloat() / it }), progressText = done)
        }
        is DownloadState.Downloaded -> when {
            installed -> build.copy(trailing = Trailing.Action(R.drawable.ic_open, "Open the app", ActionKind.Open))
            else -> offered.copy(
                text = if (isStale) offered.text else "Ready to install",
                trailing = Trailing.Action(R.drawable.ic_install, "Install the downloaded APK", ActionKind.Install),
            )
        }
        is DownloadState.Failed -> Control(
            "Download failed",
            colors.status.failed,
            if (hasApk) Trailing.Action(R.drawable.ic_refresh, "Download the APK again", ActionKind.Download) else null,
        )
        DownloadState.Idle -> when {
            !hasApk -> build
            installed -> build.copy(trailing = Trailing.Action(R.drawable.ic_open, "Open the app", ActionKind.Open))
            else -> offered.copy(trailing = Trailing.Action(R.drawable.ic_download, "Download the APK", ActionKind.Download))
        }
    }

/**
 * The status of a PR as a coloured pill: the status and a description, then after a divider the icon of what a press does
 * next, or its progress. A press on the text side opens a sheet with the details and every action; a press on an action's icon runs it.
 */
@Composable
internal fun StatusControl(
    control: Control,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
    onOpen: () -> Unit,
    onOpenRun: () -> Unit = {},
    onOpenPreview: () -> Unit = {},
) {
    val color = control.color
    // The pale status colours do not read as text on their own tint in light mode, so the text takes a darker shade
    val textColor = if (isSystemInDarkTheme()) color else lerp(color, Color.Black, 0.3f)
    val progress = control.trailing as? Trailing.Progress
    val actions = listOfNotNull(control.trailing as? Trailing.Action, control.secondary)
    var showSheet by remember { mutableStateOf(false) }
    val run = { kind: ActionKind ->
        when (kind) {
            ActionKind.Download -> onDownload()
            ActionKind.Open -> onOpen()
            ActionKind.OpenRun -> onOpenRun()
            ActionKind.OpenPreview -> onOpenPreview()
            ActionKind.Install -> onInstall()
        }
    }
    val cancelDescription = "Cancel the download"
    if (showSheet) {
        val sheetActions = listOfNotNull(
            progress?.let { SheetAction(R.drawable.ic_close, cancelDescription, onCancel) },
        ) + actions.map { action -> SheetAction(action.icon, action.description) { run(action.kind) } }
        PillSheet(
            status = control.text,
            description = control.progressText,
            apk = control.built,
            actions = sheetActions,
            onDismiss = { showSheet = false },
        )
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.defaultMinSize(minHeight = 32.dp).height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Measured after the actions, so that a long line is ellipsized instead of pushing them out.
            // A press on this side never does an action: it always opens the sheet, which lists them
            PillLines(
                status = control.text,
                statusColor = textColor,
                apk = control.built,
                progressText = control.progressText,
                color = textColor,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clickable(onClickLabel = "Show details and actions") { showSheet = true }
                    .padding(start = 12.dp, end = if (control.trailing == null) 12.dp else 10.dp, top = 4.dp, bottom = 4.dp),
            )
            if (progress != null) {
                Box(Modifier.width(1.dp).fillMaxHeight().background(color.copy(alpha = 0.3f)))
                Box(
                    Modifier
                        .width(38.dp)
                        .fillMaxHeight()
                        .clickable(onClickLabel = cancelDescription) { onCancel() }
                        .semantics { contentDescription = "${control.text} ${control.progressText.orEmpty()}. $cancelDescription" },
                    contentAlignment = Alignment.Center,
                ) {
                    val indicator = Modifier.size(16.dp)
                    if (progress.fraction != null) {
                        CircularProgressIndicator(progress = { progress.fraction }, modifier = indicator, strokeWidth = 2.5.dp, color = textColor)
                    } else {
                        CircularProgressIndicator(modifier = indicator, strokeWidth = 2.5.dp, color = textColor)
                    }
                }
            }
            actions.forEach { action ->
                Box(Modifier.width(1.dp).fillMaxHeight().background(color.copy(alpha = 0.3f)))
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .fillMaxHeight()
                        .clickable(onClickLabel = action.description) { run(action.kind) }
                        .semantics { contentDescription = action.description },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(action.icon), contentDescription = null, modifier = Modifier.size(18.dp), tint = textColor)
                }
            }
        }
    }
}

internal fun megabytes(bytes: Long): String = "%.1f".format(bytes / 1_000_000.0)

/** For Android Studio while building the page: the empty page. */
@Preview
@Composable
private fun Preview() {
    AppTheme {
        HomePageContent(
            state = HomeUiState(isLoading = false),
            initialRepo = null,
            onRefresh = {},
            onOpenSettings = {},
            onOpenAllWishlists = {},
            onDeleteRepo = {},
            appPage = { _, _ -> },
            newAppPage = {},
        )
    }
}

private fun previewSections() = listOf(
    RepoSection("LukeNeedham/AppHub", emptyList(), stack = "kmp"),
    RepoSection("LukeNeedham/Bar", emptyList(), stack = "kmp"),
    RepoSection("LukeNeedham/Android-Dock", emptyList(), stack = "kmp"),
    RepoSection("LukeNeedham/Portfolio", emptyList(), productionUrl = "https://portfolio.example", stack = "next-js"),
    RepoSection("LukeNeedham/Blog", emptyList(), productionUrl = "https://blog.example", stack = "next-js"),
    RepoSection("LukeNeedham/mum-oslo", emptyList(), stack = "web-toy"),
    RepoSection("LukeNeedham/TigersGym", emptyList(), stack = "webview"),
)

@Composable
private fun PreviewSearch(state: HomeUiState, query: String = "", types: Set<String> = emptySet()) {
    AppTheme {
        HomePageContent(
            state = state,
            initialRepo = null,
            onRefresh = {},
            onOpenSettings = {},
            onOpenAllWishlists = {},
            onDeleteRepo = {},
            appPage = { _, _ -> },
            newAppPage = {},
            startSearching = true,
            startQuery = query,
            startTypes = types,
        )
    }
}

/** Search mode just opened, with the four stacks. */
@Preview
@Composable
private fun PreviewSearching() = PreviewSearch(HomeUiState(isLoading = false, repos = previewSections()))

@Preview
@Composable
private fun PreviewSearchingKmp() = PreviewSearch(HomeUiState(isLoading = false, repos = previewSections()), types = setOf("kmp"))

@Preview
@Composable
private fun PreviewSearchingNextJsAndWebToy() = PreviewSearch(HomeUiState(isLoading = false, repos = previewSections()), types = setOf("next-js", "web-toy"))

@Preview
@Composable
private fun PreviewSearchingQueryAndType() = PreviewSearch(HomeUiState(isLoading = false, repos = previewSections()), query = "b", types = setOf("next-js", "web-toy"))

/** Nothing matches the query. */
@Preview
@Composable
private fun PreviewSearchingNoMatch() = PreviewSearch(HomeUiState(isLoading = false, repos = previewSections()), query = "zzz")

/** Only one stack: no type buttons. */
@Preview
@Composable
private fun PreviewSearchingOneStack() = PreviewSearch(HomeUiState(isLoading = false, repos = previewSections().take(3)))

/** The home page of an app with several open PRs, the second of which merges itself: how a list of PRs and the auto merge icon look in context. */
@Preview
@Composable
private fun PreviewWithPullRequests() {
    val repo = "LukeNeedham/FlagTutor"
    val state = HomeUiState(
        isLoading = false,
        repos = listOf(
            RepoSection(
                repo = repo,
                pullRequests = listOf(
                    PullRequestItem(
                        pr = PullRequest(
                            repo = repo,
                            number = 12,
                            title = "Add the flag quiz",
                            author = "LukeNeedham",
                            url = "https://github.com/$repo/pull/12",
                            isDraft = false,
                            apk = ApkBuild.Succeeded("https://github.com/$repo/releases/download/quiz-12-1/app-debug.apk", "a1b2c3d", "23/10/2026 18:27:11"),
                            webUrl = null,
                        ),
                        download = DownloadState.Idle,
                        install = InstallStatus.NotInstalled,
                    ),
                    PullRequestItem(
                        pr = PullRequest(
                            repo = repo,
                            number = 13,
                            title = "Bump common to 2.3.1",
                            author = "github-actions",
                            url = "https://github.com/$repo/pull/13",
                            isDraft = false,
                            apk = ApkBuild.InProgress(commit = "9f8e7d6", previousUrl = null),
                            webUrl = null,
                            autoMerge = true,
                        ),
                        download = DownloadState.Idle,
                        install = InstallStatus.Unknown,
                    ),
                    PullRequestItem(
                        pr = PullRequest(
                            repo = repo,
                            number = 14,
                            title = "Show the capital of every country when a flag is long-pressed, with a map",
                            author = "LukeNeedham",
                            url = "https://github.com/$repo/pull/14",
                            isDraft = true,
                            apk = ApkBuild.Failed(commit = "5c4d3e2"),
                            webUrl = null,
                        ),
                        download = DownloadState.Idle,
                        install = InstallStatus.Unknown,
                    ),
                ),
            ),
        ),
    )
    AppTheme {
        HomePageContent(
            state = state,
            initialRepo = null,
            onRefresh = {},
            onOpenSettings = {},
            onOpenAllWishlists = {},
            onDeleteRepo = {},
            newAppPage = {},
            appPage = { repoName, _ ->
                AppPageContent(
                    section = state.repos.first { it.repo == repoName },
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
                    onOpenFeedbackNotes = {},
                    onOpenMore = {},
                    onRetryCreation = {},
                )
            },
        )
    }
}
