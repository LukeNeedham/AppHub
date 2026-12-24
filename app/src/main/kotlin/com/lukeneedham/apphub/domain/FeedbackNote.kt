package com.lukeneedham.apphub.domain

enum class FeedbackStatus { Open, Sent, Done }

data class FeedbackBounds(val left: Int, val top: Int, val right: Int, val bottom: Int)

data class FeedbackComponent(
    val index: Int,
    val path: List<String>,
    val role: String?,
    val text: String?,
    val contentDescription: String?,
    val siblingIndex: Int,
    val bounds: FeedbackBounds,
    val componentImage: String?, // file name, c<index>.png
    val screenImage: String?,    // file name, c<index>-screen.png
    val screenImageScale: Float = 1f,    // pixels of screenImage over pixels of the root the bounds are in
    val componentImageScale: Float = 1f,
    val componentImageTitle: String? = null, // what componentImage shows, in words: `Button 'Save'`
    val screenImageTitle: String? = null,    // `Full screen with Button 'Save' highlighted`
) {
    /** The component as the note refers to it (the last part of its path), on one line. */
    val name: String
        get() = path.lastOrNull()?.replace(Regex("\\s+"), " ")?.trim()?.takeIf { it.isNotEmpty() } ?: "Component $index"

    /** The title of the cropped image: the one the app stored, or (for a note made before it did) the same words made from the path. */
    val componentTitle: String get() = componentImageTitle ?: name

    /** The title of the full-screen image, as above. */
    val screenTitle: String get() = screenImageTitle ?: "Full screen with $name highlighted"

    /** The title of [file], one of this component's two images. */
    fun titleOf(file: String): String = if (file == screenImage) screenTitle else componentTitle
}

/** The device and screen of a note (`docs/feedback-notes.md` in ci-workflows). A field the platform could not tell is null. */
data class FeedbackDevice(
    val densityDpi: Int,
    val densityScale: Float,
    val fontScale: Float,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val screenWidthDp: Int,
    val screenHeightDp: Int,
    val orientation: String,
    val theme: String?,
    val locale: String?,
    val layoutDirection: String,
    val manufacturer: String?,
    val model: String?,
    val apiLevel: Int?,
)

data class FeedbackNote(
    val id: String,           // a random lowercase UUID
    val appId: String,
    val repo: String,           // owner/name
    val prNumber: Int?,         // null = main build
    val branch: String?,
    val build: String,
    val route: String,
    val text: String,
    val components: List<FeedbackComponent>,
    val createdAt: Long,        // epoch millis
    val status: FeedbackStatus,
    val device: FeedbackDevice? = null, // null for a note of a build that did not record it
)
