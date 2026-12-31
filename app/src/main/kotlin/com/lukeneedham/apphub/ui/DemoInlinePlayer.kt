package com.lukeneedham.apphub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.lukeneedham.apphub.domain.DemoFailure
import com.lukeneedham.apphub.domain.DemoPlaybackState
import com.lukeneedham.apphub.domain.DemoStep
import com.lukeneedham.apphub.domain.DemoStepKind
import com.lukeneedham.apphub.domain.DemoTimeline
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * The clip on the PR page, as wide as the page: the video and its controls on the left, exactly as wide as the video so there are no bars beside it, and the
 * steps of the [timeline] in all the width that is left, as tall as the player and scrolling. No steps for a clip without a timeline or one that failed.
 */
@Composable
internal fun DemoInlinePlayer(
    state: DemoPlaybackState,
    timeline: DemoTimeline?,
    surface: @Composable () -> Unit,
    onPlayPause: () -> Unit,
    onSeek: (positionMillis: Long) -> Unit,
    onRetry: () -> Unit,
    onFullScreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxWidth().background(Color.Black)) {
        // As tall as a phone clip reads well, unless a wide one would leave the steps too little room
        val videoWidth = min(360.dp * state.aspectRatio, maxWidth * 0.6f)
        val videoHeight = videoWidth / state.aspectRatio
        val controlsHeight = 48.dp
        Row(Modifier.fillMaxWidth().height(videoHeight + controlsHeight)) {
            Column(Modifier.width(videoWidth)) {
                DemoPicture(state, timeline, surface, onPlayPause, onRetry, Modifier.size(videoWidth, videoHeight))
                DemoControls(state, onPlayPause, onSeek, onFullScreen, Modifier.height(controlsHeight), compact = true)
            }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                if (timeline != null && state.failure == null) {
                    DemoCaptions(timeline.steps, timeline.indexAt(state.positionMillis), onSeek, Modifier.fillMaxSize())
                }
            }
        }
    }
}

private val timeline = DemoTimeline(
    test = "FavouritesFlowTest.addFlagToFavourites", title = "Favourite a flag", videoWidth = 720, videoHeight = 1600, durationMillis = 30_000,
    steps = List(12) { DemoStep(it * 2_500L, (it + 1) * 2_500L, DemoStepKind.Tap, "Tap: Flag card number ${it + 1}") },
)

private val frame: @Composable () -> Unit = {
    Box(Modifier.fillMaxSize().background(Color(0xFF2B3A4A)))
}

private val playing = DemoPlaybackState(DemoPlaybackState.Status.Ready, isPlaying = true, positionMillis = 6_000, durationMillis = 30_000, aspectRatio = 9f / 20f)

@Composable
private fun PreviewOf(state: DemoPlaybackState, shown: DemoTimeline?) {
    AppTheme { DemoInlinePlayer(state, shown, surface = frame, onPlayPause = {}, onSeek = {}, onRetry = {}, onFullScreen = {}) }
}

@Preview
@Composable
private fun Preview() {
    PreviewOf(playing, timeline)
}

@Preview
@Composable
private fun PreviewFewSteps() {
    PreviewOf(playing, timeline.copy(steps = timeline.steps.take(3)))
}

@Preview
@Composable
private fun PreviewNoTimeline() {
    PreviewOf(playing, null)
}

@Preview
@Composable
private fun PreviewWideVideo() {
    PreviewOf(playing.copy(aspectRatio = 16f / 9f), timeline)
}

@Preview
@Composable
private fun PreviewFailed() {
    PreviewOf(DemoPlaybackState().failed(DemoFailure.NotFound), timeline)
}
