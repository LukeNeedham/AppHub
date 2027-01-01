package com.lukeneedham.apphub.domain

/** Why a clip did not play. */
enum class DemoFailure {
    /** The file is gone (HTTP 404): CI deletes the clips when the PR closes. */
    NotFound,

    /** Anything else: no network, a server error, a file the player cannot read. */
    Other;

    companion object {
        /** [httpCode] is the status the server answered with, null when there was no answer. */
        fun of(httpCode: Int?): DemoFailure = if (httpCode == 404 || httpCode == 410) NotFound else Other
    }
}

/** Where the player of one clip is, as the controls show it. */
data class DemoPlaybackState(
    val status: Status = Status.Buffering,
    val isPlaying: Boolean = false,
    val positionMillis: Long = 0,
    val durationMillis: Long = 0,
    val failure: DemoFailure? = null,
    /** Width over height of the picture: [defaultAspectRatio] until the player knows the real size. */
    val aspectRatio: Float = defaultAspectRatio,
) {
    companion object {
        /** The shape of every demo CI records (720x1600): the player is laid out with it, so nothing moves while a clip loads. */
        const val defaultAspectRatio = 9f / 20f
    }

    enum class Status { Buffering, Ready, Ended, Failed }

    /** How far along the clip is, 0 to 1. */
    val progress: Float
        get() = if (durationMillis <= 0) 0f else (positionMillis.toFloat() / durationMillis).coerceIn(0f, 1f)

    /** The state after the user asked to try again: back to buffering, the position kept. */
    fun retrying(): DemoPlaybackState = copy(status = Status.Buffering, failure = null, isPlaying = false)

    /** The state after a failure. */
    fun failed(why: DemoFailure): DemoPlaybackState = copy(status = Status.Failed, failure = why, isPlaying = false)
}
