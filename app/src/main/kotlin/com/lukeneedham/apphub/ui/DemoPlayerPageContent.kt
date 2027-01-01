package com.lukeneedham.apphub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.DemoBounds
import com.lukeneedham.apphub.domain.DemoHighlightSpan
import com.lukeneedham.apphub.domain.DemoStep
import com.lukeneedham.apphub.domain.DemoStepKind
import com.lukeneedham.apphub.domain.DemoTimeline
import com.lukeneedham.apphub.domain.PullRequestDemo
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * The clip full screen: black, the back arrow and the title on top, the [video] filling the rest. It is laid out inside the bounds the page gets, below the
 * debug bar of `DebugRoot`, never in a window of its own. [video] draws the player of the clip into the space it is given.
 */
@Composable
internal fun DemoPlayerPageContent(
    state: DemoPlayerUiState,
    video: @Composable (clip: PullRequestDemo, modifier: Modifier) -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleIconButton(R.drawable.ic_arrow_back, stringResource(R.string.demos_back), onClick = onBack)
            Text(
                state.clip?.title.orEmpty(),
                style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val clip = state.clip
            if (clip != null) {
                video(clip, Modifier.fillMaxSize())
            } else if (state.missing) {
                Text(
                    stringResource(R.string.demos_player_missing),
                    style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
                    color = Color.White,
                    modifier = Modifier.padding(24.dp),
                )
            }
        }
    }
}

private val timeline = DemoTimeline(
    test = "FavouritesTest.addFlag", title = "Add a flag to the favourites", videoWidth = 720, videoHeight = 1560, durationMillis = 21_000,
    steps = listOf(
        DemoStep(1_000, 7_000, DemoStepKind.Tap, "Tap: France flag card", "FlagListPage.flagCard.fr", DemoBounds(0.05f, 0.31f, 0.95f, 0.42f), DemoHighlightSpan(1_000, 2_000)),
        DemoStep(7_000, 21_000, DemoStepKind.Assert, "See: Favourite button"),
    ),
)

private val frame: @Composable (PullRequestDemo, Modifier) -> Unit = { _, modifier ->
    DemoVideoContent(
        com.lukeneedham.apphub.domain.DemoPlaybackState(com.lukeneedham.apphub.domain.DemoPlaybackState.Status.Ready, true, 5_000, 21_000),
        timeline = timeline,
        surface = { Box(Modifier.fillMaxSize().background(Color(0xFF2B3A4A))) },
        onPlayPause = {}, onSeek = {}, onRetry = {},
        modifier = modifier,
    )
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        DemoPlayerPageContent(DemoPlayerUiState(PullRequestDemo("FavouritesTest.addFlag", "Add a flag to the favourites", "https://example.com/a.mp4", 21)), frame, onBack = {})
    }
}

@Preview
@Composable
private fun PreviewMissing() {
    AppTheme { DemoPlayerPageContent(DemoPlayerUiState(missing = true), frame, onBack = {}) }
}

@Preview
@Composable
private fun PreviewLoading() {
    AppTheme { DemoPlayerPageContent(DemoPlayerUiState(), frame, onBack = {}) }
}
