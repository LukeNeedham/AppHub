package com.lukeneedham.apphub.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lukeneedham.apphub.domain.ApkBuild
import com.lukeneedham.apphub.domain.ApkDownloader
import com.lukeneedham.apphub.domain.DisplaySettings
import com.lukeneedham.apphub.domain.DownloadState
import com.lukeneedham.apphub.domain.InstallStatus
import com.lukeneedham.apphub.domain.InstallTracker
import com.lukeneedham.apphub.domain.MainApk
import com.lukeneedham.apphub.domain.MainBuildItem
import com.lukeneedham.apphub.domain.MainBuildSource
import com.lukeneedham.apphub.domain.MainRun
import com.lukeneedham.apphub.domain.NewAppCreation
import com.lukeneedham.apphub.domain.FeedbackStatus
import com.lukeneedham.apphub.domain.NewAppCreations
import com.lukeneedham.apphub.domain.NotesRepository
import com.lukeneedham.apphub.domain.WishlistCache
import com.lukeneedham.apphub.domain.PullRequest
import com.lukeneedham.apphub.domain.PullRequestSource
import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.RateLimitException
import com.lukeneedham.apphub.domain.TokenStore
import com.lukeneedham.apphub.domain.WebsitePreview
import com.lukeneedham.apphub.domain.mainKey
import com.lukeneedham.apphub.domain.newClaudeSessionUrl
import com.lukeneedham.apphub.domain.repoUrl
import com.lukeneedham.apphub.domain.statusFor
import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.text.DateFormat
import java.util.Date

data class PullRequestItem(
    val pr: PullRequest,
    val download: DownloadState,
    val install: InstallStatus,
)

/** How far the look up of an app's main build has got, which is what its row says while it has no build to show. */
enum class MainLookup { Loading, Done, Failed, NoToken }

/** One repo and its open pull requests, of which there may be none. */
data class RepoSection(
    val repo: String,
    val pullRequests: List<PullRequestItem>,
    /** Null when the repo has no main build (no `main-build` release), or there is no token to look it up with. */
    val mainBuild: MainBuildItem? = null,
    val mainLookup: MainLookup = MainLookup.Loading,
    /** The production deployment of a website; null for an app, or a website with no URL set. */
    val productionUrl: String? = null,
    /** The `stack` of the app in `apps.json` (`kmp`, `next-js`, `web-toy`, `webview`); null while unknown. */
    val stack: String? = null,
    /** Set for a project that is being created (or failed to be): there may be no such repo yet, so it has nothing else. */
    val creation: NewAppCreation? = null,
    /** The feedback notes of the app that are still open, not yet sent to Claude: the badge of its notes button. */
    val unsentNotes: Int = 0,
    /** The items of the app's wishlist: the badge of its wishlist button. Zero while not loaded. */
    val wishlistItems: Int = 0,
) {
    val url: String get() = repoUrl(repo)
    val claudeUrl: String get() = newClaudeSessionUrl(repo)
}

class HomeViewModel(
    private val source: PullRequestSource,
    private val downloader: ApkDownloader,
    private val downloads: ApkDownloads,
    private val tracker: InstallTracker,
    private val tokenStore: TokenStore,
    private val mainBuilds: MainBuildSource,
    private val displaySettings: DisplaySettings,
    private val creations: NewAppCreations,
    private val notesRepository: NotesRepository,
    private val wishlistCache: WishlistCache,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    // All of this is touched on the main thread only, from viewModelScope
    private var pullRequests = emptyList<PullRequest>()
    private var isLoading = true
    private var error: String? = null
    private var repositories = emptyList<String>()
    private var repositoriesLoadedAt = 0L
    private var loadsSinceMainBuilds = 0
    private var mainApks = emptyMap<String, MainApk>()
    private var mainRuns = emptyMap<String, MainRun>()
    private var mainLookups = emptyMap<String, MainLookup>()
    private var productionUrls = emptyMap<String, String>()
    private var stacks = emptyMap<String, String>()
    private var unsentNotes = emptyMap<String, Int>()
    private val noteWatchers = mutableMapOf<String, Job>()

    init {
        pullRequests = source.cached()
        // The apps are listed at once, as the pull requests are, and the load only brings what changed
        repositories = source.cachedRepositories()
        publish()
        refresh()
        // Downloads and installs started here or on a PR's own page
        viewModelScope.launch { downloads.changes.drop(1).collect { publish() } }
        // A new or removed token changes what GitHub allows and shows: load again
        viewModelScope.launch {
            tokenStore.token.drop(1).collect {
                mainLookups = emptyMap()
                refresh()
            }
        }
        // A PR merged from its page is gone from the lists at once, with no load
        viewModelScope.launch {
            source.merges.collect { key ->
                pullRequests = pullRequests.filter { it.key != key }
                publish()
                forgetClosedPullRequests()
            }
        }
        // The projects being created are in the list from the start, and a created one makes the list load again, to find its repo
        viewModelScope.launch {
            val done = mutableSetOf<String>()
            creations.all.collect { list ->
                publish()
                val finished = list.filter { it.isDone && it.name !in done }
                if (finished.isNotEmpty()) {
                    done += finished.map { it.name }
                    refresh()
                }
            }
        }
        // The badge of the wishlist button follows the wishlists the pages and the background load keep in the cache
        viewModelScope.launch { wishlistCache.items.drop(1).collect { publish() } }
        // Showing or hiding auto merge PRs only changes the list, so there is nothing to load
        viewModelScope.launch { displaySettings.showAutoMergePrs.drop(1).collect { publish() } }
    }

    fun refresh() {
        viewModelScope.launch { load(quiet = false) }
    }

    /**
     * Loads everything. A [quiet] load is one of [watch]: it shows no spinner, keeps the list of repos until it is [REPOSITORIES_MAX_AGE_MS] old, and leaves the
     * error alone when it fails, as the next one may well work. Returns whether the pull requests were listed.
     */
    private suspend fun load(quiet: Boolean): Boolean {
        if (!quiet) {
            isLoading = true
            publish()
        }
        var listed = false
        // Asked at the same time as the pull requests, not after them, so the apps show as soon as GitHub answers
        // A quiet load asks for them too once the list is old, so a new app shows up without a restart or a pull to refresh
        val listIsOld = System.currentTimeMillis() - repositoriesLoadedAt > REPOSITORIES_MAX_AGE_MS
        val repositoriesJob = if (quiet && !listIsOld) null else viewModelScope.launch {
            try {
                repositories = source.repositories()
                repositoriesLoadedAt = System.currentTimeMillis()
                publish()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not load the list of apps", e)
            }
        }
        try {
            pullRequests = source.openPullRequests()
            error = null
            listed = true
            // Shown at once: the main builds below cost a request per app, and a change to a pull request must not wait for them
            publish()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.e("Could not load pull requests", e)
            if (!quiet) error = describe(e)
        }
        repositoriesJob?.join()
        if (mainBuildsAreDue(quiet)) refreshMainBuilds(allRepos())
        // After the main builds, whose downloads must be kept as well
        if (listed) forgetClosedPullRequests()
        if (!quiet) isLoading = false
        publish()
        return listed
    }

    /**
     * Whether this load asks for the main builds. A load the user asked for always does; a quiet one only every [mainBuildsEveryLoads]th time, as a main
     * build changes with a push to `main` (and then takes CI minutes), not with every poll.
     */
    private fun mainBuildsAreDue(quiet: Boolean): Boolean {
        loadsSinceMainBuilds = if (quiet) loadsSinceMainBuilds + 1 else mainBuildsEveryLoads
        if (loadsSinceMainBuilds < mainBuildsEveryLoads) return false
        loadsSinceMainBuilds = 0
        return true
    }

    /**
     * Keeps the list up to date for as long as it runs: every [intervalMs] it loads quietly, and every [fastIntervalMs] while something is
     * on its way (a build in progress, a website preview not ready yet), so that the end of it shows as soon as CI has written it. Every
     * request is revalidated through the HTTP cache and a `304` does not count against the rate limit, so a poll in which nothing
     * changed is free. A load that fails waits twice as long for the next one, up to [MAX_BACKOFF] times. Run it only while Home is on screen.
     */
    suspend fun watch(intervalMs: Long = POLL_INTERVAL_MS, fastIntervalMs: Long = FAST_POLL_INTERVAL_MS) {
        var failures = 0
        while (true) {
            delay((if (somethingIsOnItsWay()) minOf(fastIntervalMs, intervalMs) else intervalMs) shl failures)
            // A pull to refresh in progress is doing the same work
            if (isLoading) continue
            failures = if (load(quiet = true)) 0 else minOf(failures + 1, MAX_BACKOFF)
        }
    }

    /** Whether something is waiting for CI: a build of main or of a pull request's APK, or the preview of a website that is not ready. */
    private fun somethingIsOnItsWay(): Boolean =
        pullRequests.any { it.apk is ApkBuild.InProgress || it.website is WebsitePreview.NotReady } ||
            mainRuns.keys.any { mainItem(it)?.building != null }

    fun downloadMain(repo: String) {
        val item = mainItem(repo) ?: return
        val apk = item.apk ?: return
        item.offer?.let { offer -> downloads.download(offer) { apk.downloadUrl } }
    }

    fun retryCreation(name: String) = creations.retry(name)

    fun cancelMain(repo: String) = downloads.cancel(mainKey(repo))

    fun installMain(repo: String) {
        mainItem(repo)?.offer?.let(downloads::install)
    }

    fun openMain(repo: String) = downloads.open(repo)

    /** Call whenever the app comes back to the foreground: an install may have finished. */
    fun onResume() {
        tracker.confirmPending()
        publish()
    }

    fun download(key: String) {
        pullRequests.firstOrNull { it.key == key }?.let(downloads::download)
    }

    fun cancelDownload(key: String) = downloads.cancel(key)

    /** Opens the system installer for an APK that is already downloaded. */
    fun install(key: String) {
        pullRequests.firstOrNull { it.key == key }?.let(downloads::install)
    }

    /** Starts the installed app of the PR. */
    fun open(key: String) {
        pullRequests.firstOrNull { it.key == key }?.let(downloads::open)
    }

    /** Merged and closed PRs vanish from the list: drop their state and their downloaded files. */
    private suspend fun forgetClosedPullRequests() {
        downloads.retainOnly(pullRequests.map { it.key }.toSet() + mainApks.keys.map(::mainKey))
        val files = pullRequests.mapNotNull { it.offer?.fileName } + mainApks.keys.mapNotNull { mainItem(it)?.offer?.fileName }
        downloader.prune(files.toSet())
    }

    private fun allRepos() = (pullRequests.map { it.repo } + repositories + creations.all.value.filter { it.isDone }.map { it.repo }).distinct()

    private fun mainItem(repo: String): MainBuildItem? {
        val apk = mainApks[repo]
        // A run goes on after it has published the APK: that one is not being built any more
        val run = mainRuns[repo]?.takeIf { it.commit == null || it.commit != apk?.commit }
        if (apk == null && run == null) return null
        val item = MainBuildItem(repo, apk, DownloadState.Idle, InstallStatus.Unknown, run)
        val offer = item.offer ?: return item
        return item.copy(download = downloads.stateOf(offer), install = tracker.statusFor(offer))
    }

    /** Loads the main build of every repo in [repos]; one that fails keeps what it showed. */
    private suspend fun refreshMainBuilds(repos: List<String>) {
        val limit = Semaphore(4)
        coroutineScope {
            repos.map { repo ->
                async {
                    try {
                        val run = limit.withPermit { mainBuilds.running(repo) }
                        val (apk, production) = limit.withPermit { mainBuilds.status(repo) to mainBuilds.productionUrl(repo) }
                        applyMain(repo, run, apk, production, limit.withPermit { mainBuilds.stack(repo) })
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Logger.e("Could not load the main build of $repo", e)
                        // What an earlier look up found still stands
                        if (mainLookups[repo] != MainLookup.Done) mainLookups = mainLookups + (repo to MainLookup.Failed)
                    }
                }
            }.awaitAll()
        }
    }

    private fun applyMain(repo: String, run: MainRun?, apk: MainApk?, productionUrl: String?, stack: String?) {
        mainLookups = mainLookups + (repo to MainLookup.Done)
        stacks = if (stack == null) stacks - repo else stacks + (repo to stack)
        mainRuns = if (run == null) mainRuns - repo else mainRuns + (repo to run)
        mainApks = when {
            apk != null -> mainApks + (repo to apk)
            // CI replaces the APK of the release while it runs: for that moment the one already known stays
            run != null -> mainApks
            else -> mainApks - repo
        }
        productionUrls = if (productionUrl == null) productionUrls - repo else productionUrls + (repo to productionUrl)
    }

    private fun publish() {
        val showAutoMerge = displaySettings.showAutoMergePrs.value
        val withPullRequests = pullRequests
            .filter { showAutoMerge || !it.autoMerge }
            .groupBy { it.repo }
            .map { (repo, prs) ->
                RepoSection(
                    repo = repo,
                    pullRequests = prs.map { PullRequestItem(it, downloads.stateOf(it), tracker.statusFor(it.offer)) },
                    mainBuild = mainItem(repo),
                    productionUrl = productionUrls[repo],
                    stack = stacks[repo],
                )
            }
        // Repos with no open pull requests come after the ones that have some
        val withNone = (repositories - withPullRequests.map { it.repo }.toSet())
            .map { RepoSection(repo = it, pullRequests = emptyList(), mainBuild = mainItem(it), productionUrl = productionUrls[it], stack = stacks[it]) }
        // A project being created, or that failed, has a page of its own until it is created: its repo may not exist yet. A created one is
        // an app like any other, even before the list of apps has it
        val listed = (withPullRequests + withNone).map { it.repo.lowercase() }.toSet()
        val notListed = creations.all.value.filter { it.repo.lowercase() !in listed }
        val creating = notListed.filterNot { it.isDone }
            .map { RepoSection(repo = it.repo, pullRequests = emptyList(), creation = it) }
        val created = notListed.filter { it.isDone }
            .map { RepoSection(repo = it.repo, pullRequests = emptyList(), mainBuild = mainItem(it.repo), productionUrl = productionUrls[it.repo], stack = stacks[it.repo]) }
        val sections = (withPullRequests + withNone + created + creating).map {
            it.copy(
                mainLookup = mainLookupOf(it.repo),
                unsentNotes = unsentNotes[it.repo] ?: 0,
                wishlistItems = wishlistCache.get(it.repo)?.size ?: 0,
            )
        }
        watchNotes(sections.filter { it.creation == null }.map { it.repo })
        _uiState.value = HomeUiState(isLoading = isLoading, error = error, repos = sections)
    }

    private fun mainLookupOf(repo: String): MainLookup =
        if (tokenStore.token.value == null) MainLookup.NoToken else mainLookups[repo] ?: MainLookup.Loading

    /** Follows the notes of each app once, to count the open ones. A failure is logged and leaves the count at zero. */
    private fun watchNotes(repos: List<String>) {
        repos.filter { it !in noteWatchers }.forEach { repo ->
            noteWatchers[repo] = viewModelScope.launch {
                try {
                    notesRepository.notesOfApp(repo).collect { notes ->
                        val open = notes.count { it.status == FeedbackStatus.Open }
                        if (unsentNotes[repo] != open) {
                            unsentNotes = unsentNotes + (repo to open)
                            publish()
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Logger.e("Could not count the notes of $repo", e)
                }
            }
        }
    }

    private fun describe(e: Exception): String =
        when (e) {
            is RateLimitException -> {
                val resets = e.resetEpochSeconds?.let { DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it * 1000)) }
                "GitHub's rate limit for anonymous requests is used up." +
                    if (resets != null) " Try again after $resets." else ""
            }
            is InvalidTokenException -> "GitHub rejected your token. Replace or remove it in Settings."
            else -> e.message ?: "Could not load pull requests"
        }

    private companion object {
        /** A poll of unchanged apps costs `304`s, which are free of the rate limit, so a change shows within this long. */
        const val POLL_INTERVAL_MS = 10_000L

        /** A quiet load asks for the main builds only every this many loads (30 s at the slow interval). */
        const val mainBuildsEveryLoads = 3

        /** How old the list of apps may get before a quiet load fetches it anew. */
        const val REPOSITORIES_MAX_AGE_MS = 10 * 60_000L

        /** While a build is on its way: a poll of the unchanged repos costs a `304`, which is free. */
        const val FAST_POLL_INTERVAL_MS = 5_000L
        const val MAX_BACKOFF = 4
    }
}
