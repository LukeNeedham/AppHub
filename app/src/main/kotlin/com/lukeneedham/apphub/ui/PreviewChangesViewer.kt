package com.lukeneedham.apphub.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.lukeneedham.apphub.domain.PreviewChange
import com.lukeneedham.apphub.domain.PreviewChangeKind
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * The previews a PR changes, full size. Swipe sideways between the previous and the new image of one preview, and up or down to the
 * next or earlier preview. It is drawn inside the page (not in a dialog window), so it never covers the debug bar of the debug root.
 * It opens at preview [startIndex], showing [startPage] (0 previous, 1 new). Back leaves.
 */
@Composable
internal fun PreviewChangesViewer(changes: List<PreviewChange>, startIndex: Int, startPage: Int, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onDismiss)
    val verticalState = rememberPagerState(initialPage = startIndex.coerceIn(0, (changes.size - 1).coerceAtLeast(0))) { changes.size }
    Surface(modifier = modifier.fillMaxSize(), color = AppTheme.current.colors.background) {
        VerticalPager(state = verticalState, modifier = Modifier.fillMaxSize().systemBarsPadding()) { index ->
            // Only the preview the viewer opened on starts at the pressed side; the others start on the new image
            PreviewChangePager(changes[index], if (index == startIndex) startPage else 1)
        }
    }
}

@Composable
private fun PreviewChangePager(change: PreviewChange, initialPage: Int) {
    val pagerState = rememberPagerState(initialPage = initialPage) { 2 }
    Column(Modifier.fillMaxSize().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        contentScale = ContentScale.Fit,
                    )
                } else {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("None", style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp), color = AppTheme.current.colors.text.secondary)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            repeat(2) { i ->
                val color = if (pagerState.currentPage == i) AppTheme.current.colors.accent.background else AppTheme.current.colors.border
                Box(Modifier.padding(4.dp).size(8.dp).clip(CircleShape).background(color))
            }
        }
    }
}

private val previewChanges = listOf(
    PreviewChange("QuizPage · QuizPageScreenshot", PreviewChangeKind.Modified, "https://example.com/main.png", "https://example.com/pr.png"),
    PreviewChange("ScorePill · ScorePillScreenshot", PreviewChangeKind.New, null, "https://example.com/pill.png"),
)

/** Opens on the new image of the first of two changed previews. */
@Preview
@Composable
private fun Preview() {
    AppTheme { PreviewChangesViewer(previewChanges, startIndex = 0, startPage = 1, onDismiss = {}) }
}

/** Opens on the second preview, a new one with no previous image. */
@Preview
@Composable
private fun PreviewNewPreview() {
    AppTheme { PreviewChangesViewer(previewChanges, startIndex = 1, startPage = 0, onDismiss = {}) }
}
