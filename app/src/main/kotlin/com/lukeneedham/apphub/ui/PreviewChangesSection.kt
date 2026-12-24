package com.lukeneedham.apphub.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.lukeneedham.apphub.domain.PreviewChange
import com.lukeneedham.apphub.domain.PreviewChangeKind
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * The previews a PR changes compared with main, taken from the CI's "Preview changes" comment: for each, the image
 * on main next to the image of the PR. A press opens the pressed one full size in a pager (previous, new). Draws nothing when nothing changed.
 */
@Composable
internal fun PreviewChangesSection(changes: List<PreviewChange>, modifier: Modifier = Modifier) {
    if (changes.isEmpty()) return
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    var openPage by rememberSaveable { mutableStateOf(1) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Preview changes", style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp))
        changes.forEachIndexed { index, change ->
            PreviewChangeCard(change, onOpen = { page -> openPage = page; open = index })
        }
    }
    changes.getOrNull(open ?: -1)?.let { change ->
        PreviewChangeDialog(change, openPage, onDismiss = { open = null })
    }
}

@Composable
private fun PreviewChangeCard(change: PreviewChange, onOpen: (page: Int) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClickLabel = "View ${change.title} large", onClick = { onOpen(1) }),
        shape = RoundedCornerShape(16.dp),
        color = AppTheme.current.colors.card,
        border = BorderStroke(1.dp, AppTheme.current.colors.border),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(change.title, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp), maxLines = 1)
                    change.subtitle?.let {
                        Text(it, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp), color = AppTheme.current.colors.text.secondary, maxLines = 1)
                    }
                }
                KindChip(change.kind)
            }
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PreviewImage("Main", change.beforeUrl, change.isIcon, Modifier.weight(1f).clickable { onOpen(0) })
                PreviewImage("This PR", change.afterUrl, change.isIcon, Modifier.weight(1f).clickable { onOpen(1) })
            }
        }
    }
}

@Composable
private fun PreviewChangeDialog(change: PreviewChange, initialPage: Int, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = AppTheme.current.colors.background) {
            val pagerState = rememberPagerState(initialPage = initialPage) { 2 }
            Column(
                Modifier.fillMaxSize().systemBarsPadding().padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(change.name, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp), modifier = Modifier.weight(1f))
                    KindChip(change.kind)
                }
                HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
                    val title = if (page == 0) "Previous" else "New"
                    val url = if (page == 0) change.beforeUrl else change.afterUrl
                    Column(
                        Modifier.fillMaxSize().padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(title, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold))
                        if (url != null) {
                            AsyncImage(
                                model = url,
                                contentDescription = "$title preview",
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentScale = if (change.isIcon) ContentScale.Inside else ContentScale.Fit,
                            )
                        } else {
                            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text("None", style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp), color = AppTheme.current.colors.text.secondary)
                            }
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(2) { i ->
                        val color = if (pagerState.currentPage == i) AppTheme.current.colors.accent.background else AppTheme.current.colors.border
                        Box(Modifier.padding(4.dp).size(8.dp).clip(CircleShape).background(color))
                    }
                }
            }
        }
    }
}

/** One side of a change: a caption over the image, or over a placeholder when that side has none (a new or removed preview). */
@Composable
private fun PreviewImage(caption: String, url: String?, isIcon: Boolean, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(caption, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp), color = AppTheme.current.colors.text.secondary)
        val shape = RoundedCornerShape(8.dp)
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = "$caption preview",
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 80.dp)
                    .clip(shape)
                    .background(AppTheme.current.colors.background),
                // An icon is a few pixels wide: stretched to the card it turns into blocks, so it keeps its own size
                contentScale = if (isIcon) ContentScale.Inside else ContentScale.FillWidth,
            )
        } else {
            // Takes the height left by the row, which the other side's image sets, so both sides are as tall
            Box(
                Modifier.fillMaxWidth().weight(1f).heightIn(min = 80.dp).clip(shape).background(AppTheme.current.colors.background),
                contentAlignment = Alignment.Center,
            ) {
                Text("None", style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp), color = AppTheme.current.colors.text.secondary)
            }
        }
    }
}

@Composable
private fun KindChip(kind: PreviewChangeKind) {
    val (text, color) = when (kind) {
        PreviewChangeKind.New -> "New" to AppTheme.current.colors.status.installed
        PreviewChangeKind.Modified -> "Modified" to AppTheme.current.colors.status.stale
        PreviewChangeKind.Removed -> "Removed" to AppTheme.current.colors.status.failed
    }
    Text(
        text,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
        color = color,
        fontWeight = FontWeight.SemiBold,
    )
}
