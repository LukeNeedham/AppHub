package com.lukeneedham.apphub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** One demo clip of a pull request full screen, going on from [startMillis]. */
@Composable
fun DemoPlayerPage(repo: String, number: Int, index: Int, startMillis: Long, onBack: () -> Unit) {
    val viewModel = koinViewModel<DemoPlayerViewModel>(parameters = { parametersOf(repo, number, index) })
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DemoPlayerPageContent(
        state = state,
        video = { clip, modifier ->
            val video = rememberDemoVideo(clip.url, clip.timelineUrl, startMillis, autoplay = true)
            DemoVideoContent(
                state = video.state,
                timeline = video.timeline,
                surface = { DemoSurface(video.playback.player) },
                onPlayPause = { if (video.state.isPlaying) video.playback.pause() else video.playback.play() },
                onSeek = video.playback::seekTo,
                onRetry = video.retry,
                onFullScreen = null,
                modifier = modifier,
                fillAvailableHeight = true,
            )
        },
        onBack = onBack,
    )
}
