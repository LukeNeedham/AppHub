package com.lukeneedham.apphub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lukeneedham.apphub.domain.DemoFailure
import com.lukeneedham.apphub.domain.DemoBounds
import com.lukeneedham.apphub.domain.DemoHighlightSpan
import com.lukeneedham.apphub.domain.DemoPlaybackState
import com.lukeneedham.apphub.domain.DemoStep
import com.lukeneedham.apphub.domain.DemoStepKind
import com.lukeneedham.apphub.domain.DemoTimeline
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * A clip full screen: the [DemoPicture] takes the height that is left, with the controls under it and under them the numbered steps of the [timeline]
 * (none when it has no timeline), which scroll in a strip so the picture stays big.
 */
@Composable
internal fun DemoVideoContent(
    state: DemoPlaybackState,
    timeline: DemoTimeline?,
    surface: @Composable () -> Unit,
    onPlayPause: () -> Unit,
    onSeek: (positionMillis: Long) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().background(Color.Black)) {
        DemoPicture(state, timeline, surface, onPlayPause, onRetry, Modifier.weight(1f).fillMaxWidth())
        DemoControls(state, onPlayPause, onSeek, onFullScreen = null)
        if (timeline != null && state.failure == null) {
            DemoCaptions(timeline.steps, timeline.indexAt(state.positionMillis), onSeek, Modifier.heightIn(max = 168.dp))
        }
    }
}

private val timeline = DemoTimeline(
    test = "FavouritesFlowTest.addFlagToFavourites", title = "Favourite a flag", videoWidth = 720, videoHeight = 1560, durationMillis = 12_000,
    steps = listOf(
        DemoStep(700, 4_500, DemoStepKind.Tap, "Tap: France flag card", "FlagListPage.flagCard.fr", DemoBounds(0.05f, 0.31f, 0.95f, 0.42f), DemoHighlightSpan(700, 1_700)),
        DemoStep(4_500, 8_000, DemoStepKind.System, "System: Network offline"),
        DemoStep(8_000, 12_000, DemoStepKind.Assert, "See: Favourite button", "FlagPage.favouriteButton", DemoBounds(0.7f, 0.05f, 0.95f, 0.1f), DemoHighlightSpan(8_000, 9_000)),
    ),
)

private val frame: @Composable () -> Unit = {
    Box(Modifier.fillMaxSize().background(Color(0xFF2B3A4A)))
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        DemoVideoContent(
            DemoPlaybackState(DemoPlaybackState.Status.Ready, isPlaying = true, positionMillis = 1_000, durationMillis = 12_000),
            timeline = timeline,
            surface = frame, onPlayPause = {}, onSeek = {}, onRetry = {},
            modifier = Modifier.size(320.dp, 640.dp),
        )
    }
}

@Preview
@Composable
private fun PreviewBuffering() {
    AppTheme {
        DemoVideoContent(DemoPlaybackState(), timeline = null, surface = frame, onPlayPause = {}, onSeek = {}, onRetry = {}, modifier = Modifier.size(320.dp, 640.dp))
    }
}

@Preview
@Composable
private fun PreviewFailed() {
    AppTheme {
        DemoVideoContent(
            DemoPlaybackState().failed(DemoFailure.NotFound),
            timeline = timeline,
            surface = frame, onPlayPause = {}, onSeek = {}, onRetry = {},
            modifier = Modifier.size(320.dp, 640.dp),
        )
    }
}

@Preview
@Composable
private fun PreviewSystemStep() {
    AppTheme {
        DemoVideoContent(
            DemoPlaybackState(DemoPlaybackState.Status.Ready, isPlaying = false, positionMillis = 5_000, durationMillis = 12_000),
            timeline = timeline,
            surface = frame, onPlayPause = {}, onSeek = {}, onRetry = {},
            modifier = Modifier.size(320.dp, 640.dp),
        )
    }
}

@Preview
@Composable
private fun PreviewNoTimeline() {
    AppTheme {
        DemoVideoContent(
            DemoPlaybackState(DemoPlaybackState.Status.Ready, isPlaying = true, positionMillis = 1_000, durationMillis = 12_000),
            timeline = null,
            surface = frame, onPlayPause = {}, onSeek = {}, onRetry = {},
            modifier = Modifier.size(320.dp, 640.dp),
        )
    }
}
