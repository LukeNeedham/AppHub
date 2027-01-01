package com.lukeneedham.apphub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.DemoBounds
import com.lukeneedham.apphub.domain.DemoHighlightSpan
import com.lukeneedham.apphub.domain.DemoFailure
import com.lukeneedham.apphub.domain.DemoPlaybackState
import com.lukeneedham.apphub.domain.DemoStep
import com.lukeneedham.apphub.domain.DemoStepKind
import com.lukeneedham.apphub.domain.DemoTimeline
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * The picture of a playing clip: the [surface] (just the screen of the app), the highlight of the step in force over it, a spinner while it buffers, or the
 * error with *Retry* when it failed. Tapping it plays or pauses.
 */
@Composable
internal fun DemoPicture(
    state: DemoPlaybackState,
    timeline: DemoTimeline?,
    surface: @Composable () -> Unit,
    onPlayPause: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loading = stringResource(R.string.demos_loading)
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().clickable(enabled = state.failure == null, onClick = onPlayPause)) { surface() }
        if (state.failure == null) DemoHighlight(timeline?.highlightAt(state.positionMillis), state.aspectRatio)
        when {
            state.failure != null -> DemoErrorView(state.failure, onRetry = onRetry, modifier = Modifier.background(Color.Black.copy(alpha = 0.7f)))
            state.status == DemoPlaybackState.Status.Buffering -> CircularProgressIndicator(Modifier.size(32.dp).semantics { contentDescription = loading })
        }
    }
}

private val timeline = DemoTimeline(
    test = "FavouritesFlowTest.addFlagToFavourites", title = "Favourite a flag", videoWidth = 720, videoHeight = 1600, durationMillis = 12_000,
    steps = listOf(DemoStep(700, 4_500, DemoStepKind.Tap, "Tap: France flag card", "FlagListPage.flagCard.fr", DemoBounds(0.05f, 0.31f, 0.95f, 0.42f), DemoHighlightSpan(700, 1_700))),
)

private val frame: @Composable () -> Unit = {
    Box(Modifier.fillMaxSize().background(Color(0xFF2B3A4A)))
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        DemoPicture(
            DemoPlaybackState(DemoPlaybackState.Status.Ready, isPlaying = true, positionMillis = 1_000, durationMillis = 12_000),
            timeline, surface = frame, onPlayPause = {}, onRetry = {}, modifier = Modifier.size(162.dp, 360.dp),
        )
    }
}

@Preview
@Composable
private fun PreviewBuffering() {
    AppTheme { DemoPicture(DemoPlaybackState(), timeline = null, surface = frame, onPlayPause = {}, onRetry = {}, modifier = Modifier.size(162.dp, 360.dp)) }
}

@Preview
@Composable
private fun PreviewFailed() {
    AppTheme {
        DemoPicture(
            DemoPlaybackState().failed(DemoFailure.NotFound),
            timeline, surface = frame, onPlayPause = {}, onRetry = {}, modifier = Modifier.size(162.dp, 360.dp),
        )
    }
}
