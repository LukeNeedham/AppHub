package com.lukeneedham.apphub.domain

/**
 * Reads what the CI says of a pull request. CI generates the description of every PR (`scripts/pr_description.py` in
 * LukeNeedham/ci-workflows): its build, previews, screenshots and a website's preview are blocks between markers such as
 * `<!-- build -->` and `<!-- /build -->`, read by [generatedBlock]. A PR from before that has comments of the CI instead
 * (the APK comment of `android_pr_build.yml`, a web deploy link posted by whatever hosts the preview), which the rest of this reads.
 */
object CommentParser {

    private val apkUrl = Regex("""https://github\.com/[^\s)]+/releases/download/[^\s)]+\.apk""")
    private val commit = Regex("""\*\*Commit:\*\*\s*\[`([0-9a-fA-F]{7,40})`]""")
    private val built = Regex("""\*\*Built:\*\*\s*(\d{2}/\d{2}/\d{4} \d{2}:\d{2}:\d{2})""")
    private val run = Regex("""\*\*Run:\*\*\s*\[[^\]]*]\((https://github\.com/[^)\s]+/actions/runs/\d+)\)""")
    private val anyUrl = Regex("""https://[^\s)>\]"'<]+""")

    /** Hosts that serve web previews. A URL on one of these in a comment is taken as the deploy link. */
    val previewHosts = listOf(
        "netlify.app",
        "vercel.app",
        "pages.dev",
        "web.app",
        "firebaseapp.com",
        "surge.sh",
        "onrender.com",
        "fly.dev",
        "herokuapp.com",
        "github.io",
    )

    private val generatedMarkers = listOf("build", "previews-diff", "screenshots", "web-preview-link")

    /**
     * The block [name] of a generated description, from its opening marker to its closing one, both included; null when the
     * block is not there. [name] is `build`, `previews-diff`, `screenshots` or `web-preview-link`.
     */
    fun generatedBlock(body: String?, name: String): String? {
        if (body == null) return null
        val start = body.indexOf("<!-- $name -->")
        if (start < 0) return null
        val endMarker = "<!-- /$name -->"
        val end = body.indexOf(endMarker, start)
        return if (end < 0) null else body.substring(start, end + endMarker.length)
    }

    /**
     * Whether [body] is a description the CI generated, which says everything the comments used to say. An app has a `build` block, a
     * website (which has no build) its `web-preview-link` block.
     */
    fun isGenerated(body: String?): Boolean =
        generatedBlock(body, "build") != null || generatedBlock(body, "web-preview-link") != null

    private val appHubLine = Regex("""^\s*📦[^\n]*\n?""")

    /**
     * What the author wrote in a generated description: the text after the AppHub line and before the first generated block. Null when
     * there is none. A description that is not generated is the text as it is.
     */
    fun parseDescriptionText(body: String?): String? {
        if (body == null) return null
        if (!isGenerated(body)) return body.trim().takeIf { it.isNotEmpty() }
        val firstBlock = generatedMarkers.map { body.indexOf("<!-- $it -->") }.filter { it >= 0 }.minOrNull() ?: body.length
        return body.substring(0, firstBlock).replace(appHubLine, "").trim().takeIf { it.isNotEmpty() }
    }

    /** Null when the comment is not the APK comment. */
    fun parseApkBuild(body: String, updatedAtMillis: Long? = null): ApkBuild? {
        val sha = commit.find(body)?.groupValues?.get(1) ?: return null
        val url = apkUrl.find(body)?.value
        return when {
            body.contains("Build succeeded") -> url?.let { ApkBuild.Succeeded(it, sha, built.find(body)?.groupValues?.get(1), updatedAtMillis) }
            body.contains("Build in progress") -> ApkBuild.InProgress(sha, url, run.find(body)?.groupValues?.get(1))
            body.contains("Build failed") -> ApkBuild.Failed(sha)
            body.contains("Build cancelled") -> ApkBuild.Cancelled(sha)
            else -> null
        }
    }

    private const val WEBSITE_MARKER = "Sticky Pull Request Commentweb-preview-link"
    private val websiteUrl = Regex("""<!--\s*preview-url:\s*(https://\S+?)\s*-->""")
    private val vercelState = Regex("""\*\*Vercel:\*\*\s*(\S+)""")

    /**
     * The preview of a website, from the comment of the CI with the header `web-preview-link` (ci-workflows `scripts/web_preview.py`): the URL is on
     * a line of its own, `<!-- preview-url: URL -->`. Null when [body] is not that comment.
     */
    fun parseWebsitePreview(body: String): WebsitePreview? {
        if (!body.contains(WEBSITE_MARKER) && !body.contains("<!-- web-preview-link -->")) return null
        val url = websiteUrl.find(body)?.groupValues?.get(1)
        return when {
            url != null && body.contains("Preview needs a login") -> WebsitePreview.NeedsLogin(url)
            url != null -> WebsitePreview.Ready(url)
            else -> WebsitePreview.NotReady(vercelState.find(body)?.groupValues?.get(1))
        }
    }

    /** The newest website preview among [commentBodies] (oldest first); null if the CI posted none. */
    fun parseWebsitePreview(commentBodies: List<String>): WebsitePreview? =
        commentBodies.mapNotNull(::parseWebsitePreview).lastOrNull()

    /** The first preview URL in the comment, or null. */
    fun parseWebUrl(body: String): String? =
        anyUrl.findAll(body)
            .map { it.value.trimEnd('.', ',', ';') }
            .firstOrNull { url -> hostOf(url)?.let(::isPreviewHost) == true }

    private const val PREVIEWS_MARKER = "<!-- previews-diff -->"
    private val imgSrc = Regex("""<img\b[^>]*?\bsrc\s*=\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
    private val markdownImage = Regex("""!\[[^\]]*]\((https://[^)\s]+)\)""")
    private val rowLabel = Regex("""^`([^`]+)`\s*(?:\(([A-Za-z]+)\))?""")

    /**
     * The changed previews of the "Preview changes" comment of the CI (marked `<!-- previews-diff -->`): one table row
     * each, with the name and kind in the first cell and the image on main and on the PR in the next two.
     * Null when [body] is not that comment; empty when it says nothing changed.
     */
    fun parsePreviewChanges(body: String): List<PreviewChange>? {
        if (!body.contains(PREVIEWS_MARKER)) return null
        return parsePreviewTable(body) + parsePreviewSections(body)
    }

    private fun parsePreviewTable(body: String): List<PreviewChange> =
        body.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("|") }
            .mapNotNull(::parsePreviewRow)
            .toList()

    private val imgAlt = Regex("""<img\b[^>]*?\balt\s*=\s*"([^"]*)"""", RegexOption.IGNORE_CASE)
    private val sectionTitle = Regex("""^\*\*(.+?)\s*\([^()]*\)\*\*\s*$""")

    /**
     * The layout of a "Preview changes" comment with a heading per kind (`### Changed`, `### New`, `### Removed`), a
     * `#### Page` heading per page, then per preview a bold `**Name (main → this PR)**` line followed by its image(s),
     * the one on main first.
     */
    private fun parsePreviewSections(body: String): List<PreviewChange> {
        val changes = mutableListOf<PreviewChange>()
        var kindHeading: PreviewChangeKind? = null
        var page: String? = null
        var title: String? = null
        for (raw in body.lineSequence()) {
            val line = raw.trim()
            when {
                line.startsWith("####") -> { page = line.trimStart('#').trim(); title = null }
                line.startsWith("###") -> {
                    val heading = line.trimStart('#').trim().lowercase()
                    kindHeading = when {
                        heading.startsWith("new") || heading.startsWith("added") -> PreviewChangeKind.New
                        heading.startsWith("removed") || heading.startsWith("deleted") -> PreviewChangeKind.Removed
                        heading.startsWith("changed") || heading.startsWith("modified") -> PreviewChangeKind.Modified
                        else -> null
                    }
                    page = null
                    title = null
                }
                sectionTitle.matches(line) -> title = sectionTitle.find(line)?.groupValues?.get(1)
                line.contains("<img", ignoreCase = true) || markdownImage.containsMatchIn(line) -> {
                    val images = (imgSrc.findAll(line).map { it.groupValues[1] } + markdownImage.findAll(line).map { it.groupValues[1] }).toList()
                    if (images.isEmpty()) continue
                    val name = imgAlt.find(line)?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
                        ?: listOfNotNull(page, title).joinToString(" · ").ifEmpty { null }
                        ?: continue
                    val change = if (images.size >= 2) {
                        PreviewChange(name, kindHeading ?: PreviewChangeKind.Modified, images[0], images[1])
                    } else if (kindHeading == PreviewChangeKind.Removed) {
                        PreviewChange(name, PreviewChangeKind.Removed, images[0], null)
                    } else {
                        PreviewChange(name, PreviewChangeKind.New, null, images[0])
                    }
                    changes += change
                    title = null
                }
            }
        }
        return changes
    }

    private fun parsePreviewRow(line: String): PreviewChange? {
        val cells = line.trim().trim('|').split('|').map { it.trim() }
        if (cells.size < 3) return null
        val label = rowLabel.find(cells[0]) ?: return null // the header and the `---` row do not start with a name
        val before = imageOf(cells[1])
        val after = imageOf(cells[2])
        val kind = when (label.groupValues[2].lowercase()) {
            "new" -> PreviewChangeKind.New
            "removed" -> PreviewChangeKind.Removed
            "modified" -> PreviewChangeKind.Modified
            else -> when {
                before == null && after != null -> PreviewChangeKind.New
                after == null && before != null -> PreviewChangeKind.Removed
                else -> PreviewChangeKind.Modified
            }
        }
        if (before == null && after == null) return null
        return PreviewChange(label.groupValues[1], kind, before, after)
    }

    private fun imageOf(cell: String): String? =
        (imgSrc.find(cell) ?: markdownImage.find(cell))?.groupValues?.get(1)

    /** The changes of the newest "Preview changes" comment among [commentBodies] (oldest first); empty if there is none. */
    fun parsePreviewChanges(commentBodies: List<String>): List<PreviewChange> =
        commentBodies.mapNotNull(::parsePreviewChanges).lastOrNull().orEmpty()

    private val sessionUrl = Regex("""https://claude\.ai/code/session_[A-Za-z0-9_-]+""")

    /** The first Claude Code session link in any of [texts] (the PR description, then comments). */
    fun parseSessionUrl(texts: List<String?>): String? =
        texts.firstNotNullOfOrNull { text -> text?.let { sessionUrl.find(it)?.value } }

    /** The newest APK build and web link across a PR's comments, oldest first. */
    fun parse(commentBodies: List<String>): Pair<ApkBuild?, String?> = parse(commentBodies.map { it to null })

    /** As above, each comment with the moment it was last edited (epoch milliseconds), which dates the build. */
    @JvmName("parseDated")
    fun parse(comments: List<Pair<String, Long?>>): Pair<ApkBuild?, String?> {
        var apk: ApkBuild? = null
        var web: String? = null
        for ((body, updatedAt) in comments) {
            val build = parseApkBuild(body, updatedAt)
            if (build != null) {
                apk = build
            } else {
                web = parseWebUrl(body) ?: web
            }
        }
        return apk to web
    }

    private fun hostOf(url: String): String? =
        url.removePrefix("https://").substringBefore('/').substringBefore('?').substringBefore(':')
            .lowercase().takeIf { it.isNotEmpty() }

    private fun isPreviewHost(host: String) = previewHosts.any { host == it || host.endsWith(".$it") }
}
