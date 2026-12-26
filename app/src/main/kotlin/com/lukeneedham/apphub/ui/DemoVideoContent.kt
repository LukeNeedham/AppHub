package com.lukeneedham.apphub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import com.lukeneedham.apphub.domain.DemoFailure
import com.lukeneedham.apphub.domain.DemoPlaybackState
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * A playing clip: the [surface] with the picture, a spinner while it buffers, the controls under it, or the error with *Retry* when it failed. Tapping the
 * picture plays or pauses. The width is the caller's; the height follows the shape of the video, unless [fillAvailableHeight] (full screen) takes what is left.
 */
@Composable
internal fun DemoVideoContent(
    state: DemoPlaybackState,
    surface: @Composable () -> Unit,
    onPlayPause: () -> Unit,
    onSeek: (positionMillis: Long) -> Unit,
    onRetry: () -> Unit,
    onFullScreen: (() -> Unit)?,
    modifier: Modifier = Modifier,
    fillAvailableHeight: Boolean = false,
) {
    val loading = stringResource(R.string.demos_loading)
    Column(modifier.fillMaxWidth().background(Color.Black)) {
        // The picture wraps the video: as wide as the player, as tall as the shape of the video says. A full screen player takes the height it is given instead
        val shape = if (fillAvailableHeight) Modifier.weight(1f) else Modifier.aspectRatio(state.aspectRatio)
        Box(shape.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxSize().clickable(enabled = state.failure == null, onClick = onPlayPause)) { surface() }
            when {
                state.failure != null -> DemoErrorView(state.failure, onRetry = onRetry, modifier = Modifier.background(Color.Black.copy(alpha = 0.7f)))
                state.status == DemoPlaybackState.Status.Buffering -> CircularProgressIndicator(Modifier.size(32.dp).semantics { contentDescription = loading })
            }
        }
        DemoControls(state, onPlayPause, onSeek, onFullScreen, compact = !fillAvailableHeight)
    }
}

private val frame: @Composable () -> Unit = {
    Box(Modifier.fillMaxSize().background(Color(0xFF2B3A4A)))
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        DemoVideoContent(
            DemoPlaybackState(DemoPlaybackState.Status.Ready, isPlaying = true, positionMillis = 4_000, durationMillis = 12_000),
            surface = frame, onPlayPause = {}, onSeek = {}, onRetry = {}, onFullScreen = {},
            modifier = Modifier.width(180.dp),
        )
    }
}

@Preview
@Composable
private fun PreviewBuffering() {
    AppTheme {
        DemoVideoContent(DemoPlaybackState(), surface = frame, onPlayPause = {}, onSeek = {}, onRetry = {}, onFullScreen = {}, modifier = Modifier.width(180.dp))
    }
}

@Preview
@Composable
private fun PreviewFailed() {
    AppTheme {
        DemoVideoContent(
            DemoPlaybackState().failed(DemoFailure.NotFound),
            surface = frame, onPlayPause = {}, onSeek = {}, onRetry = {}, onFullScreen = null,
            modifier = Modifier.width(180.dp),
        )
    }
}
