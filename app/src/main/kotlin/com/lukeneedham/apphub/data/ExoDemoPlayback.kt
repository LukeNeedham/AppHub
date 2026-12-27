package com.lukeneedham.apphub.data

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.lukeneedham.apphub.domain.DemoFailure
import com.lukeneedham.apphub.domain.DemoPlaybackState
import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

/** Makes the players of the demo clips: ExoPlayer, reading through the app's one OkHttp client so every request shows on the network page of the debug kit. */
class ExoDemoPlayerFactory(private val context: Context, private val client: OkHttpClient) {
    fun create(url: String, startPositionMillis: Long, playWhenReady: Boolean): ExoDemoPlayback {
        val sources = DefaultMediaSourceFactory(OkHttpDataSource.Factory(client))
        val player = ExoPlayer.Builder(context).setMediaSourceFactory(sources).build()
        return ExoDemoPlayback(player, url, startPositionMillis, playWhenReady)
    }
}

/**
 * One clip in an ExoPlayer, as a [state] the controls draw. Main thread only. [release] frees the player: call it when the clip leaves the screen.
 */
class ExoDemoPlayback(
    val player: ExoPlayer,
    private val url: String,
    startPositionMillis: Long,
    playWhenReady: Boolean,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var ticker: Job? = null
    private val _state = MutableStateFlow(DemoPlaybackState(positionMillis = startPositionMillis))
    val state: StateFlow<DemoPlaybackState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) = publish()

        override fun onVideoSizeChanged(videoSize: VideoSize) = publish()

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            publish()
            if (isPlaying) startTicker() else ticker?.cancel()
        }

        override fun onPlayerError(error: PlaybackException) {
            val http = generateSequence<Throwable>(error) { it.cause }.filterIsInstance<HttpDataSource.InvalidResponseCodeException>().firstOrNull()
            Logger.w("Demo clip $url failed: ${error.errorCodeName}", error)
            _state.value = _state.value.failed(DemoFailure.of(http?.responseCode))
        }
    }

    init {
        player.addListener(listener)
        player.playWhenReady = playWhenReady
        prepare(startPositionMillis)
    }

    private fun prepare(positionMillis: Long) {
        player.setMediaItem(MediaItem.fromUri(url), positionMillis)
        player.prepare()
    }

    fun play() {
        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
        player.play()
    }

    fun pause() = player.pause()

    fun seekTo(positionMillis: Long) {
        player.seekTo(positionMillis)
        publish()
    }

    /** Tries the clip again, from where it was. */
    fun retry() {
        _state.value = _state.value.retrying()
        player.playWhenReady = true
        prepare(_state.value.positionMillis)
    }

    fun release() {
        ticker?.cancel()
        scope.cancel()
        player.removeListener(listener)
        player.release()
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (true) {
                publish()
                delay(tickMillis)
            }
        }
    }

    /** The shape of the picture as it is shown (the pixel shape counted); null until the player knows the size. */
    private fun aspectRatioOf(size: VideoSize): Float? =
        if (size.width > 0 && size.height > 0) size.width * size.pixelWidthHeightRatio / size.height else null

    private fun publish() {
        if (_state.value.status == DemoPlaybackState.Status.Failed) return
        val duration = player.duration.takeIf { it > 0 } ?: 0L
        _state.value = DemoPlaybackState(
            status = when (player.playbackState) {
                Player.STATE_READY -> DemoPlaybackState.Status.Ready
                Player.STATE_ENDED -> DemoPlaybackState.Status.Ended
                else -> DemoPlaybackState.Status.Buffering
            },
            isPlaying = player.isPlaying,
            positionMillis = player.currentPosition.coerceAtLeast(0),
            durationMillis = duration,
            aspectRatio = aspectRatioOf(player.videoSize) ?: _state.value.aspectRatio,
        )
    }

    private companion object {
        /** Finer than the controls need, so a highlight and a caption change within a tenth of a second of their time. */
        const val tickMillis = 100L
    }
}
