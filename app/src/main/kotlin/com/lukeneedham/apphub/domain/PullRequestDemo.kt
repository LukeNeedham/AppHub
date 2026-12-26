package com.lukeneedham.apphub.domain

import kotlinx.serialization.Serializable

/** One demo video of a pull request: [test] is `Class.method` of the UI test that recorded it, [url] the MP4, [durationSeconds] its length when known, [timelineUrl] the JSON timeline (steps, captions, highlights) next to it. */
@Serializable
data class PullRequestDemo(
    val test: String,
    val title: String,
    val url: String,
    val durationSeconds: Int? = null,
    val timelineUrl: String? = null,
)

/** The demo videos CI recorded for a pull request. [recording] is true while CI still records more of them. */
@Serializable
data class PullRequestDemos(
    val clips: List<PullRequestDemo> = emptyList(),
    val recording: Boolean = false,
) {
    /** Nothing to show: no clip and no recording on its way. */
    val isEmpty: Boolean get() = clips.isEmpty() && !recording

    companion object {
        val none = PullRequestDemos()
    }
}
