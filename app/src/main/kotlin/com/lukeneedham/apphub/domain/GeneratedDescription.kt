package com.lukeneedham.apphub.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull

/**
 * Reads the description of a pull request that CI generates (`scripts/pr_description.py`, `docs/pr-description.md` in
 * LukeNeedham/ci-workflows). Nothing is taken from the text a person reads: every part sits between `<!-- name -->` and
 * `<!-- /name -->`, and what AppHub needs of the build, the previews and a website's preview is a hidden `<!-- name-data: JSON -->`
 * line inside its block. A PR from before that has comments instead, which [CommentParser] reads.
 */
object GeneratedDescription {

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * The block [name], from its opening marker to its closing one, both included; null when the body has no such block.
     */
    fun blockOf(body: String?, name: String): String? {
        if (body == null) return null
        val start = body.indexOf("<!-- $name -->")
        if (start < 0) return null
        val endMarker = "<!-- /$name -->"
        val end = body.indexOf(endMarker, start)
        return if (end < 0) null else body.substring(start, end + endMarker.length)
    }

    /** What lies between the markers of the block [name]; null when there is no such block or it is empty. */
    fun contentOf(body: String?, name: String): String? =
        blockOf(body, name)
            ?.removePrefix("<!-- $name -->")?.removeSuffix("<!-- /$name -->")
            ?.trim()?.takeIf { it.isNotEmpty() }

    /**
     * Whether [body] is a description the CI generated, which says everything the comments used to say. Every generated description
     * has its `apphub-link` block.
     */
    fun isGenerated(body: String?): Boolean = blockOf(body, "apphub-link") != null

    /** What the author wrote (the `description` of the file of the PR); null when there is none, or the file is wrong. */
    fun text(body: String?): String? = contentOf(body, "description")

    /** The Claude Code session link. */
    fun session(body: String?): String? = contentOf(body, "session")

    private fun dataOf(block: String?, name: String): String? {
        if (block == null) return null
        val open = "<!-- $name: "
        val start = block.indexOf(open)
        if (start < 0) return null
        val from = start + open.length
        val end = block.indexOf(" -->", from)
        return if (end < 0) null else block.substring(from, end)
    }

    @Serializable
    private class BuildData(
        val state: String,
        val commit: String? = null,
        val apk: String? = null,
        val run: String? = null,
        val time: String? = null,
        val previousApk: String? = null,
    )

    /** The build of the PR; null when there is none. [updatedAtMillis] is when the description was last edited, which dates a finished build. */
    fun build(body: String?, updatedAtMillis: Long? = null): ApkBuild? {
        val data = decode<BuildData>(dataOf(blockOf(body, "build"), "build-data")) ?: return null
        val commit = data.commit?.take(SHORT_SHA)
        return when (data.state) {
            "succeeded" -> data.apk?.let { ApkBuild.Succeeded(it, commit, data.time, updatedAtMillis) }
            "building" -> ApkBuild.InProgress(commit, data.previousApk, data.run)
            "failed" -> ApkBuild.Failed(commit)
            "cancelled" -> ApkBuild.Cancelled(commit)
            else -> null
        }
    }

    /**
     * The steps of the testing instructions (the `testing` of the file of the PR, which CI numbers in the text a person reads): the hidden
     * `testing-data` list of its block, each trimmed, blank and repeated ones left out. Empty when the PR has none.
     */
    fun testSteps(body: String?): List<String> =
        decode<List<String>>(dataOf(blockOf(body, "testing"), "testing-data")).orEmpty()
            .map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    @Serializable
    private class PreviewData(val name: String, val kind: String, val before: String? = null, val after: String? = null)

    /** Every changed preview; empty when none changed. */
    fun previewChanges(body: String?): List<PreviewChange> {
        val list = decode<List<PreviewData>>(dataOf(blockOf(body, "previews-diff"), "previews-data")).orEmpty()
        return list.mapNotNull { item ->
            val kind = when (item.kind) {
                "new" -> PreviewChangeKind.New
                "removed" -> PreviewChangeKind.Removed
                "modified" -> PreviewChangeKind.Modified
                else -> return@mapNotNull null
            }
            if (item.before == null && item.after == null) null else PreviewChange(item.name, kind, item.before, item.after)
        }
    }

    @Serializable
    private class WebData(val state: String, val url: String? = null, @SerialName("vercel") val vercel: String? = null)

    /** The preview of a website; null when the PR has none. */
    fun website(body: String?): WebsitePreview? {
        val data = decode<WebData>(dataOf(blockOf(body, "web-preview-link"), "web-data")) ?: return null
        return when {
            data.state == "ready" && data.url != null -> WebsitePreview.Ready(data.url)
            data.state == "needs-login" && data.url != null -> WebsitePreview.NeedsLogin(data.url)
            data.state == "not-ready" -> WebsitePreview.NotReady(data.vercel)
            else -> null
        }
    }

    /**
     * The demo videos of the PR, from the hidden `demos-data` line of the `demos` block (`docs/ui-tests.md` in ci-workflows), for the PR of [repo]
     * (`owner/name`, where the clips live on the branch `demos`). The data is either a list of clips or an object with the list under `clips` (or
     * `demos`) and a `status`; a clip names its file by `url`, or by `path` on the branch. Read leniently: a clip that is not usable is dropped, and
     * anything unexpected, or no block, is [PullRequestDemos.none].
     */
    fun demos(body: String?, repo: String): PullRequestDemos {
        val root = dataOf(blockOf(body, "demos"), "demos-data")
            ?.let { runCatching { json.parseToJsonElement(it) }.getOrNull() } ?: return PullRequestDemos.none
        val list: JsonArray?
        var recording = false
        when (root) {
            is JsonArray -> list = root
            is JsonObject -> {
                list = (root["clips"] ?: root["demos"]) as? JsonArray
                recording = isRecording(root["status"] ?: root["state"]) || (root["recording"] as? JsonPrimitive)?.contentOrNull == "true"
            }
            else -> return PullRequestDemos.none
        }
        val clips = list.orEmpty().mapNotNull { clipOf(it, repo) }
        return PullRequestDemos(clips, recording)
    }

    private fun isRecording(status: JsonElement?): Boolean =
        (status as? JsonPrimitive)?.contentOrNull?.lowercase() in setOf("recording", "pending", "running", "in_progress", "in-progress", "building")

    private fun clipOf(element: JsonElement, repo: String): PullRequestDemo? {
        val clip = element as? JsonObject ?: return null
        fun text(vararg keys: String): String? =
            keys.firstNotNullOfOrNull { (clip[it] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotEmpty) }
        val url = text("url")?.takeIf(DemoUrls::isPlayable) ?: text("path", "file")?.let { DemoUrls.of(repo, it) } ?: return null
        val seconds = listOf("durationSec", "durationSeconds", "duration", "seconds").firstNotNullOfOrNull { (clip[it] as? JsonPrimitive)?.doubleOrNull }
        val test = text("test") ?: ""
        val title = text("demo", "title", "name") ?: test.ifEmpty { return null }
        val timeline = text("timeline")?.let { if (DemoUrls.isPlayable(it)) it else DemoUrls.of(repo, it) }
        return PullRequestDemo(test, title, url, seconds?.takeIf { it > 0 }?.let { Math.round(it).toInt() }, timeline)
    }

    private inline fun <reified T> decode(text: String?): T? =
        text?.let { runCatching { json.decodeFromString<T>(it) }.getOrNull() }

    private const val SHORT_SHA = 7
}
