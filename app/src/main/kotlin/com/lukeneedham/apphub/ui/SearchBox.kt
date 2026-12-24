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
import com.lukeneedham.apphub.domain.PullRequestRef
import com.lukeneedham.apphub.domain.AppType
import com.lukeneedham.apphub.domain.WebsitePreview
import com.lukeneedham.apphub.domain.ageText
import com.lukeneedham.apphub.domain.formatTimestamp
import com.lukeneedham.apphub.data.AppIconRequest
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lukeneedham.apphub.ui.theme.AppThemeValues
import com.lukeneedham.apphub.ui.theme.AppTheme
import org.koin.compose.viewmodel.koinViewModel

/**
 * What search mode of Home shows under the app bar: the search box and, when there is more than one type of project, a button per type.
 * Stateless: the page owns the query and the picked types.
 */
@Composable
internal fun SearchBox(
    query: String,
    onQueryChange: (String) -> Unit,
    types: List<AppType>,
    pickedTypes: Set<AppType>,
    onToggleType: (AppType) -> Unit,
    onClose: () -> Unit,
) {
    Column {
        SearchField(query = query, onQueryChange = onQueryChange, onClose = onClose)
        if (types.size > 1) TypeFilters(types = types, picked = pickedTypes, onToggle = onToggleType)
    }
}

/** The box that filters the icon row while searching; it takes the focus (and so the keyboard) as it appears. */
@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val colors = AppTheme.current.colors
    val textStyle = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 16.sp, lineHeight = 24.sp, color = colors.text.primary)
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(colors.text.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onClose() }),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).focusRequester(focus),
        decorationBox = { field ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(24.dp))
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = colors.text.secondary)
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Search apps", style = textStyle.copy(color = colors.text.secondary))
                    field()
                }
                // Leaves search mode, like the system back
                Icon(
                    painterResource(R.drawable.ic_close),
                    contentDescription = "Close search",
                    tint = colors.text.secondary,
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onClose).minimumInteractiveComponentSize(),
                )
            }
        },
    )
}

/** The buttons under the search box, one per type of project; a picked one keeps only that type in the results. */
@Composable
private fun TypeFilters(types: List<AppType>, picked: Set<AppType>, onToggle: (AppType) -> Unit) {
    val colors = AppTheme.current.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        types.forEach { type ->
            val on = type in picked
            val shape = RoundedCornerShape(16.dp)
            Text(
                type.label,
                style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = if (on) colors.action else colors.text.secondary),
                modifier = Modifier
                    .clip(shape)
                    .background(if (on) colors.action.copy(alpha = 0.18f) else colors.card.copy(alpha = 0.4f))
                    .border(1.dp, if (on) colors.action else colors.border, shape)
                    .clickable { onToggle(type) }
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
    }
}


@Composable
private fun PreviewBox(query: String, types: List<AppType>, picked: Set<AppType>) {
    AppTheme {
        Box(Modifier.background(AppTheme.current.colors.background)) {
            SearchBox(query = query, onQueryChange = {}, types = types, pickedTypes = picked, onToggleType = {}, onClose = {})
        }
    }
}

/** Search mode just opened: no query, no type picked. */
@Preview
@Composable
private fun Preview() = PreviewBox(query = "", types = AppType.entries, picked = emptySet())

@Preview
@Composable
private fun PreviewQuery() = PreviewBox(query = "dock", types = AppType.entries, picked = emptySet())

@Preview
@Composable
private fun PreviewAppsPicked() = PreviewBox(query = "", types = AppType.entries, picked = setOf(AppType.App))

@Preview
@Composable
private fun PreviewWebsitesPickedWithQuery() = PreviewBox(query = "next", types = AppType.entries, picked = setOf(AppType.Website))

/** Only one type among the projects: there is nothing to filter, so no buttons. */
@Preview
@Composable
private fun PreviewOneType() = PreviewBox(query = "", types = listOf(AppType.App), picked = emptySet())

@Preview
@Composable
private fun PreviewLongQuery() = PreviewBox(query = "a very long search text that does not fit in one line of the box", types = AppType.entries, picked = emptySet())
