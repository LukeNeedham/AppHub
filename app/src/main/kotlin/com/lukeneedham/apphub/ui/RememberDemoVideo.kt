package com.lukeneedham.apphub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lukeneedham.apphub.data.DemoTimelineLoader
import com.lukeneedham.apphub.data.ExoDemoPlayback
import com.lukeneedham.apphub.data.ExoDemoPlayerFactory
import com.lukeneedham.apphub.domain.DemoPlaybackState
import com.lukeneedham.apphub.domain.DemoTimeline
import org.koin.compose.koinInject

/** A player of one clip, where it is now, and its [timeline] (null while it loads, or when the clip has none: no overlay). [retry] tries the video, and the timeline if it is missing, again. */
internal class DemoVideoHandle(
    val playback: ExoDemoPlayback,
    val state: DemoPlaybackState,
    val timeline: DemoTimeline?,
    val retry: () -> Unit,
)

/**
 * Makes the player of the clip at [url] while the caller is on screen, and releases it when it leaves. It starts at [startMillis] and plays at once when
 * [autoplay]; without it the clip is loaded and waits. The timeline at [timelineUrl] (captions and highlights) is fetched alongside; a missing one is no overlay. The position and whether it played are saved, so the clip goes on from there after the screen is turned; the app going to the background pauses it.
 */
@Composable
internal fun rememberDemoVideo(url: String, timelineUrl: String?, startMillis: Long, autoplay: Boolean): DemoVideoHandle {
    val factory = koinInject<ExoDemoPlayerFactory>()
    var savedPosition by rememberSaveable(url) { mutableLongStateOf(startMillis) }
    var savedPlaying by rememberSaveable(url) { mutableStateOf(autoplay) }
    // A clip that was only loaded (not playing) and is then picked is made again, now to play
    val playback = remember(url, autoplay) { factory.create(url, savedPosition, autoplay || savedPlaying) }
    DisposableEffect(playback) { onDispose { playback.release() } }
    val loader = koinInject<DemoTimelineLoader>()
    var timelineTry by remember(url) { mutableIntStateOf(0) }
    val timeline by produceState<DemoTimeline?>(null, timelineUrl, timelineTry) { value = timelineUrl?.let { loader.load(it) } }
    val state by playback.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.positionMillis, state.isPlaying, state.status) {
        savedPosition = state.positionMillis
        savedPlaying = state.isPlaying || state.status == DemoPlaybackState.Status.Buffering
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { playback.pause() }
    return DemoVideoHandle(playback, state, timeline) {
        playback.retry()
        if (timeline == null) timelineTry++
    }
}
