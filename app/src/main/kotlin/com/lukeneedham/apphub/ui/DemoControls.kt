package com.lukeneedham.apphub.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.DemoDuration
import com.lukeneedham.apphub.domain.DemoPlaybackState
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * Play or pause, the seek bar with the time and, when [onFullScreen] is set, the button that opens the clip full screen. The seek bar follows the finger
 * while it is dragged and seeks when it is let go. [compact] leaves out the times, for a player of half the width.
 */
@Composable
internal fun DemoControls(
    state: DemoPlaybackState,
    onPlayPause: () -> Unit,
    onSeek: (positionMillis: Long) -> Unit,
    onFullScreen: (() -> Unit)?,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    val shownProgress = dragging ?: state.progress
    val shownMillis = (shownProgress * state.durationMillis).toLong()
    val seekDescription = stringResource(R.string.demos_seek)
    Row(modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPlayPause) {
            Icon(
                painterResource(if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                contentDescription = stringResource(if (state.isPlaying) R.string.demos_pause else R.string.demos_resume),
                tint = Color.White,
            )
        }
        if (!compact) Text(
            DemoDuration.format(shownMillis),
            style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
            color = Color.White.copy(alpha = 0.7f),
        )
        Slider(
            value = shownProgress,
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                dragging?.let { onSeek((it * state.durationMillis).toLong()) }
                dragging = null
            },
            enabled = state.durationMillis > 0,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp).semantics { contentDescription = seekDescription },
        )
        if (!compact) Text(
            DemoDuration.format(state.durationMillis),
            style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
            color = Color.White.copy(alpha = 0.7f),
        )
        if (onFullScreen != null) {
            IconButton(onClick = onFullScreen) {
                Icon(painterResource(R.drawable.ic_fullscreen), contentDescription = stringResource(R.string.demos_fullscreen), tint = Color.White)
            }
        }
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        DemoControls(
            DemoPlaybackState(DemoPlaybackState.Status.Ready, isPlaying = true, positionMillis = 7_000, durationMillis = 21_000),
            onPlayPause = {},
            onSeek = {},
            onFullScreen = {},
        )
    }
}

@Preview
@Composable
private fun PreviewPausedWithoutFullScreen() {
    AppTheme {
        DemoControls(
            DemoPlaybackState(DemoPlaybackState.Status.Ready, positionMillis = 0, durationMillis = 65_000),
            onPlayPause = {},
            onSeek = {},
            onFullScreen = null,
        )
    }
}

@Preview
@Composable
private fun PreviewCompact() {
    AppTheme {
        DemoControls(
            DemoPlaybackState(DemoPlaybackState.Status.Ready, isPlaying = true, positionMillis = 7_000, durationMillis = 21_000),
            onPlayPause = {}, onSeek = {}, onFullScreen = {}, modifier = Modifier.width(180.dp), compact = true,
        )
    }
}

@Preview
@Composable
private fun PreviewLengthUnknown() {
    AppTheme { DemoControls(DemoPlaybackState(), onPlayPause = {}, onSeek = {}, onFullScreen = {}) }
}
