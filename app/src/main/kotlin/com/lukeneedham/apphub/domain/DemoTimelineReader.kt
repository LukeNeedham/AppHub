package com.lukeneedham.apphub.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/**
 * Reads the JSON timeline of a clip, leniently: unknown keys are ignored, every field may be missing or of the wrong type, a step that cannot be used is
 * dropped (the others stay), and a file that cannot be read, or has no usable step, is no timeline (null): the clip then plays with no overlay.
 */
object DemoTimelineReader {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun read(text: String?): DemoTimeline? {
        if (text.isNullOrBlank()) return null
        val root = runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonObject ?: return null
        val steps = (root["steps"] as? JsonArray).orEmpty().mapNotNull(::stepOf).sortedBy { it.startMillis }
        if (steps.isEmpty()) return null
        val video = root["video"] as? JsonObject
        return DemoTimeline(
            test = root.text("test").orEmpty(),
            title = root.text("demo").orEmpty(),
            videoWidth = video?.long("width")?.takeIf { it > 0 }?.toInt(),
            videoHeight = video?.long("height")?.takeIf { it > 0 }?.toInt(),
            durationMillis = video?.long("durationMs")?.takeIf { it > 0 },
            steps = steps,
        )
    }

    private fun stepOf(element: JsonElement): DemoStep? {
        val step = element as? JsonObject ?: return null
        val start = step.long("startMs") ?: return null
        val end = step.long("endMs") ?: return null
        val caption = step.text("caption") ?: return null
        if (start < 0 || end <= start) return null
        val bounds = boundsOf(step["bounds"] as? JsonObject)
        val highlight = highlightOf(step["highlight"] as? JsonObject)
        return DemoStep(start, end, DemoStepKind.of(step.text("kind")), caption, step.text("tag"), bounds, highlight)
    }

    private fun highlightOf(highlight: JsonObject?): DemoHighlightSpan? {
        if (highlight == null) return null
        val start = highlight.long("startMs") ?: return null
        val end = highlight.long("endMs") ?: return null
        return if (start >= 0 && end > start) DemoHighlightSpan(start, end) else null
    }

    private fun boundsOf(bounds: JsonObject?): DemoBounds? {
        if (bounds == null) return null
        val left = bounds.fraction("left") ?: return null
        val top = bounds.fraction("top") ?: return null
        val right = bounds.fraction("right") ?: return null
        val bottom = bounds.fraction("bottom") ?: return null
        return if (right > left && bottom > top) DemoBounds(left, top, right, bottom) else null
    }

    private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotEmpty)

    private fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.let { it.longOrNull ?: it.doubleOrNull?.toLong() }

    /** A number from 0 to 1, as a float. */
    private fun JsonObject.fraction(key: String): Float? =
        (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.doubleOrNull?.takeIf { it in 0.0..1.0 }?.toFloat()
}
