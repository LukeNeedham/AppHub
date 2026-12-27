package com.lukeneedham.apphub.domain

import kotlinx.serialization.Serializable
import java.io.File
import java.net.URLEncoder

/** The state of the APK build, as reported by the shared CI comment on a pull request. */
@Serializable
sealed interface ApkBuild {
    val commit: String?

    @Serializable
    /**
     * [builtAt] is the time the CI comment states, as written (the CI's own timezone); null if absent.
     * [builtAtMillis] is the same moment as epoch milliseconds, from when the comment was last edited; null if unknown.
     */
    data class Succeeded(
        val url: String,
        override val commit: String?,
        val builtAt: String? = null,
        val builtAtMillis: Long? = null,
    ) : ApkBuild

    /**
     * [previousUrl] is the stale APK of the last build, kept in the comment while a new one builds, and
     * [previousBuiltAtMillis] the moment it was built, if known.
     */
    @Serializable
    data class InProgress(
        override val commit: String?,
        val previousUrl: String?,
        val runUrl: String? = null,
        val previousBuiltAtMillis: Long? = null,
    ) : ApkBuild

    @Serializable
    data class Failed(override val commit: String?) : ApkBuild

    @Serializable
    data class Cancelled(override val commit: String?) : ApkBuild
}

/**
 * The preview of a pull request of a website, as the CI of ci-workflows reports it in its comment `web-preview-link`
 * (`web_pr.yml`, `docs/next-js-app.md` there). A website has no APK: this is what its pill shows instead.
 */
@Serializable
sealed interface WebsitePreview {
    /** The URL of the preview, when there is one. */
    val url: String?

    /** The preview is up and opens without a login. */
    @Serializable
    data class Ready(override val url: String) : WebsitePreview

    /** The preview is up, but Vercel asks for a login to open it: Deployment Protection is on for previews. */
    @Serializable
    data class NeedsLogin(override val url: String) : WebsitePreview

    /** Vercel has not finished the preview, or it failed. [state] is what Vercel says (`in_progress`, `failure`...). */
    @Serializable
    data class NotReady(val state: String?) : WebsitePreview {
        override val url: String? get() = null
    }
}

/** Whether the pull request is still open, was merged, or was closed without a merge. */
@Serializable
enum class PullRequestState { Open, Merged, Closed }

@Serializable
data class PullRequest(
    /** `owner/name` */
    val repo: String,
    val number: Int,
    val title: String,
    val author: String,
    val url: String,
    val isDraft: Boolean,
    /** Null when no CI comment has been posted yet. */
    val apk: ApkBuild?,
    val webUrl: String?,
    /** A Claude Code session linked from the PR description or comments. */
    val sessionUrl: String? = null,
    /** The PR description, as written (Markdown); null when empty. */
    val description: String? = null,
    /** The previews this PR changes compared with main, from the CI's "Preview changes" comment; empty when none or not posted. */
    val previewChanges: List<PreviewChange> = emptyList(),
    /** The steps for a manual tester, from the `testing` of the PR's `pr.json`; empty when there are none (a PR from before, or a `ci` PR). */
    val testSteps: List<String> = emptyList(),
    /** The preview of a website (a project with no APK); null for an app, or before the CI has commented. */
    val website: WebsitePreview? = null,
    val state: PullRequestState = PullRequestState.Open,
    /** CI merges this PR itself once every job has passed: `"automerge": true` in its `pr.json`. */
    val autoMerge: Boolean = false,
    /** The draft PR that tries a pre-release of the `common` library and is never merged: `"libraryPreview": true` in its `pr.json`. */
    val libraryPreview: Boolean = false,
    /** The demo videos CI recorded with the UI tests of the PR, from the `demos` block of its generated description; none for a PR without. */
    val demos: PullRequestDemos = PullRequestDemos.none,
    /** The branch the PR comes from (its head ref); null when not known. */
    val branch: String? = null,
) {
    val key: String get() = "$repo#$number"

    /**
     * The APK to offer: this commit's if its build succeeded, or while a newer build runs the previous
     * one, flagged [ApkTarget.isStale] because it does not include the latest commits.
     */
    val downloadableApk: ApkTarget?
        get() = if (state != PullRequestState.Open) null else when (val build = apk) {
            is ApkBuild.Succeeded -> ApkTarget(build.url, build.commit ?: tagOf(build.url), isStale = false)
            is ApkBuild.InProgress -> build.previousUrl?.let { ApkTarget(it, "stale-${tagOf(it)}", isStale = true) }
            else -> null
        }

    /** When the APK of the latest commit was built, as the CI comment states it; null while it is not known. */
    val builtAt: String? get() = (apk as? ApkBuild.Succeeded)?.builtAt

    /** The GitHub Actions run building the APK, while one does and the comment links it; null otherwise. */
    val buildingRunUrl: String? get() = (apk as? ApkBuild.InProgress)?.runUrl

    /** When the APK on offer was built, as epoch milliseconds: the latest build's, or the stale one's while a new one builds; null if not known. */
    val apkBuiltAtMillis: Long?
        get() = when (val build = apk) {
            is ApkBuild.Succeeded -> build.builtAtMillis
            is ApkBuild.InProgress -> build.previousBuiltAtMillis
            else -> null
        }

    /** Unique per PR and build, so a new build is downloaded again and old files can be pruned. */
    val apkFileName: String
        get() = "${repo.replace('/', '_')}-$number-${downloadableApk?.buildId ?: "unknown"}.apk"

    /** The APK on offer as something that can be downloaded and installed, if there is one. */
    val offer: ApkOffer?
        get() = downloadableApk?.let { ApkOffer(key, repo, it.buildId, apkFileName) }

    private fun tagOf(url: String) = url.substringAfter("/releases/download/").substringBefore('/')
}

/** How a preview differs from main. */
@Serializable
enum class PreviewChangeKind { New, Modified, Removed }

/**
 * One preview that changed in a PR. [name] is what the CI calls it (`SettingsPage · SettingsPageScreenshot`),
 * [beforeUrl] the image on main (null for a new preview) and [afterUrl] the image of the PR (null for a removed one).
 */
@Serializable
data class PreviewChange(
    val name: String,
    val kind: PreviewChangeKind,
    val beforeUrl: String?,
    val afterUrl: String?,
) {
    /** The page or component the preview belongs to: the part of [name] before ` · `. */
    val title: String get() = name.substringBefore(" · ")

    /** The name of the preview itself, when [name] has one after ` · `; null otherwise. */
    val subtitle: String? get() = name.substringAfter(" · ", "").ifEmpty { null }
}

/** An APK that can be downloaded. [buildId] tells builds apart: the commit, or the release tag for a stale one. */
data class ApkTarget(val url: String, val buildId: String, val isStale: Boolean)

/** The GitHub page of the repo `owner/name`. */
fun repoUrl(repo: String) = "https://github.com/$repo"

/** The app icon every app keeps at the root of its repo `owner/name`; absent (404) for repos without one. */
fun repoIconUrl(repo: String) = "https://raw.githubusercontent.com/$repo/HEAD/app-icon.png"

/** Opens Claude Code ready to start a new session on the repo `owner/name`. */
fun newClaudeSessionUrl(repo: String) = "https://claude.ai/code/new?repo=" + URLEncoder.encode(repo, "UTF-8")

sealed interface DownloadState {
    data object Idle : DownloadState
    data class Downloading(val bytes: Long, val total: Long?) : DownloadState
    data class Downloaded(val file: File) : DownloadState
    data class Failed(val message: String) : DownloadState
}

/** How the APK on a PR relates to what is installed on this device. */
enum class InstallStatus {
    /** Nothing is known about the app yet, as it has never been downloaded through AppHub. */
    Unknown,
    NotInstalled,

    /** The installed app is a different build from this PR's. */
    DifferentBuild,

    /** The installed app is this PR's build. */
    Installed,
}

/** GitHub's request allowance: [limit] an hour, [remaining] of it left. */
data class RateLimitInfo(val limit: Int, val remaining: Int)

/** GitHub answered 401: the saved token is wrong, revoked or expired. */
class InvalidTokenException : Exception("GitHub rejected the token")

class RateLimitException(val resetEpochSeconds: Long?) : Exception("GitHub rate limit reached")
