package com.lukeneedham.apphub.data

import com.lukeneedham.apphub.domain.ApkBuild
import com.lukeneedham.apphub.domain.CommentParser
import com.lukeneedham.apphub.domain.GeneratedDescription
import com.lukeneedham.apphub.domain.PullRequestDemos
import com.lukeneedham.apphub.domain.PreviewChange
import com.lukeneedham.apphub.domain.PrFile
import com.lukeneedham.apphub.domain.PullRequest
import com.lukeneedham.apphub.domain.PullRequestSource
import com.lukeneedham.apphub.domain.RateLimitException
import com.lukeneedham.apphub.domain.WebsitePreview
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

/**
 * Only apps listed in the common repo (ci-workflows `apps.json`), and the common repo itself, are shown. One request lists every open PR, then one more per PR reads its comments. The comments are read on
 * every refresh: the CI edits its comment in place, and GitHub does not bump a PR's `updated_at` for an
 * edited comment, so nothing cheap says whether a cached result is still right. The requests are
 * revalidated through the HTTP cache, and a `304` does not count against the rate limit, which is what
 * keeps this affordable on the anonymous limit of 60 requests an hour.
 */
class PullRequestRepository(
    private val api: GithubApi,
    private val cache: PullRequestCache,
) : PullRequestSource {

    /**
     * The apps of `apps.json`, and the common repo itself: it owns the apps and is in no list of its own, but it has
     * PRs, a wishlist and a Claude session like any app, so it is shown as one.
     */
    private suspend fun shownRepos(): Set<String> = api.commonApps() + COMMON_REPO.lowercase()

    override fun cached(): List<PullRequest> = cache.load().values.map { it.pr }

    /** Merged from here and perhaps still listed by GitHub, whose search lags behind: hidden until it stops listing them. */
    private val mergedHere: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val mergeEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)

    override val merges: Flow<String> = mergeEvents.asSharedFlow()

    override fun markMerged(repo: String, number: Int) {
        val key = "$repo#$number"
        mergedHere += key
        cache.save(cache.load() - key)
        mergeEvents.tryEmit(key)
    }

    override suspend fun repositories(): List<String> {
        val apps = shownRepos()
        return api.repositories().filter { it.lowercase() in apps }.also(cache::saveRepositories)
    }

    override fun cachedRepositories(): List<String> = cache.loadRepositories()

    override suspend fun find(repo: String, number: Int): PullRequest? {
        val issue = api.issue(repo, number)?.toOpenIssue() ?: return null
        // Not saved to the cache: that holds the open pull requests only
        return fetch(issue).pr
    }

    override suspend fun openPullRequests(): List<PullRequest> {
        val apps = shownRepos()
        // Only the apps listed in the common repo: the search covers every repo of the owner
        val listed = api.openPullRequests().mapNotNull { it.toOpenIssue() }.filter { it.repo.lowercase() in apps }
        // Once GitHub stops listing a PR merged here, it needs no remembering
        mergedHere.retainAll(listed.map { it.key }.toSet())
        val issues = listed.filter { it.key !in mergedHere }
        val known = cache.load()
        val resolved = ConcurrentHashMap<String, CachedPullRequest>()
        try {
            coroutineScope {
                val limit = Semaphore(4)
                issues.map { issue ->
                    async {
                        resolved[issue.key] = limit.withPermit { fetch(issue, known[issue.key]) }
                    }
                }.awaitAll()
            }
        } catch (e: Exception) {
            // Keep what did load (for example before the rate limit hit), so the next try only needs the rest
            cache.save(known + resolved)
            throw e
        }
        val ordered = issues.map { resolved.getValue(it.key) }
        cache.save(ordered.associateBy { it.pr.key })
        return ordered.map { it.pr }
    }

    private suspend fun fetch(issue: OpenIssue, known: CachedPullRequest? = null): CachedPullRequest {
        val repo = issue.repo
        val generated = GeneratedDescription.isGenerated(issue.body)
        // The description CI generates says everything the comments used to: only a PR from before that needs its comments
        val comments = if (generated) emptyList() else api.comments(repo, issue.number).map { it.toIssueComment() }
        val bodies = comments.map { it.body }
        val parsed: ApkBuild?
        val web: String?
        val website: WebsitePreview?
        val previewChanges: List<PreviewChange>
        if (generated) {
            parsed = GeneratedDescription.build(issue.body, issue.updatedAtMillis())
            website = GeneratedDescription.website(issue.body)
            web = null
            previewChanges = GeneratedDescription.previewChanges(issue.body)
        } else {
            val (apkOfComments, webOfComments) = CommentParser.parse(comments.map { it.body to it.updatedAtMillis })
            parsed = apkOfComments
            web = webOfComments
            website = CommentParser.parseWebsitePreview(bodies)
            previewChanges = CommentParser.parsePreviewChanges(bodies)
        }
        val apk = parsed.withPreviousBuildTime(repo)
        val flags = prFlagsOf(issue, known)
        return CachedPullRequest(
            updatedAt = issue.updatedAt,
            pr = PullRequest(
                repo = repo,
                number = issue.number,
                // A PR title can carry a whole commit message: keep the first line
                title = issue.title.lineSequence().first().trim(),
                author = issue.author,
                url = issue.url,
                isDraft = issue.isDraft,
                apk = apk,
                // The CI's own comment names the preview exactly; otherwise the first preview host in any comment (Vercel's bot, Netlify...)
                webUrl = website?.url ?: web,
                sessionUrl = if (generated) GeneratedDescription.session(issue.body) else CommentParser.parseSessionUrl(listOf(issue.body) + bodies),
                description = if (generated) GeneratedDescription.text(issue.body) else issue.body?.trim()?.takeIf { it.isNotEmpty() },
                previewChanges = previewChanges,
                testSteps = if (generated) GeneratedDescription.testSteps(issue.body) else emptyList(),
                website = website,
                state = issue.state,
                autoMerge = flags.autoMerge,
                libraryPreview = flags.libraryPreview,
                branch = issue.headRef,
                demos = if (generated) GeneratedDescription.demos(issue.body, repo) else PullRequestDemos.none,
            ),
        )
    }

    /**
     * What `PRs/<branch>/pr.json` says about the PR (`"automerge": true`, `"libraryPreview": true`). The file changes only with a push, which changes
     * `updated_at`, so the answer of an earlier refresh stands while that is the same; a failed read keeps the earlier answer (or none) instead of failing the refresh.
     */
    private suspend fun prFlagsOf(issue: OpenIssue, known: CachedPullRequest?): PrFile.Flags {
        val earlier = known?.pr?.let { PrFile.Flags(it.autoMerge, it.libraryPreview) } ?: PrFile.Flags()
        if (known != null && known.updatedAt == issue.updatedAt) return earlier
        val branch = issue.headRef ?: return earlier
        return try {
            PrFile.flags(api.fileOnBranch(issue.repo, PrFile.pathOf(branch), branch))
        } catch (e: CancellationException) {
            throw e
        } catch (e: RateLimitException) {
            throw e
        } catch (e: Exception) {
            earlier
        }
    }

    /** A stale APK is dated by the release it was published in: the comment says nothing of when it was built. */
    private suspend fun ApkBuild?.withPreviousBuildTime(repo: String): ApkBuild? {
        if (this !is ApkBuild.InProgress || previousUrl == null) return this
        val tag = previousUrl.substringAfter("/releases/download/").substringBefore('/')
        val publishedAt = try {
            api.releasePublishedAt(repo, tag)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Without the date the stale build still shows, just undated
            null
        }
        val millis = publishedAt?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
        return copy(previousBuiltAtMillis = millis)
    }

    companion object {
        /** The repo that owns the CI workflows and `apps.json`; shown on Home like an app. */
        const val COMMON_REPO = "LukeNeedham/ci-workflows"
    }
}
