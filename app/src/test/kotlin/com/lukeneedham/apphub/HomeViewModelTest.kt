package com.lukeneedham.apphub

import com.lukeneedham.apphub.data.FakeNotesRepository
import com.lukeneedham.apphub.domain.WishlistCache
import com.lukeneedham.apphub.domain.ApkBuild
import com.lukeneedham.apphub.domain.ApkDownloader
import com.lukeneedham.apphub.domain.ApkInstaller
import com.lukeneedham.apphub.domain.DownloadEvent
import com.lukeneedham.apphub.domain.DownloadState
import com.lukeneedham.apphub.domain.InstallLaunch
import com.lukeneedham.apphub.domain.InstallStatus
import com.lukeneedham.apphub.domain.InstallTracker
import com.lukeneedham.apphub.domain.MainApk
import com.lukeneedham.apphub.domain.MainBuildSource
import com.lukeneedham.apphub.domain.MainRun
import com.lukeneedham.apphub.domain.MainPhase
import com.lukeneedham.apphub.domain.PullRequest
import com.lukeneedham.apphub.domain.NewAppCreations
import com.lukeneedham.apphub.domain.NewAppProgress
import com.lukeneedham.apphub.domain.NewAppSource
import com.lukeneedham.apphub.domain.NewAppStack
import com.lukeneedham.apphub.domain.PullRequestSource
import com.lukeneedham.apphub.domain.DisplaySettings
import com.lukeneedham.apphub.domain.TokenStore
import com.lukeneedham.apphub.ui.ApkDownloads
import com.lukeneedham.apphub.ui.HomeViewModel
import com.lukeneedham.apphub.ui.MainLookup
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun pr(
        number: Int,
        repo: String = "LukeNeedham/FlagTutor",
        commit: String = "abc1234",
        title: String = "PR $number",
        autoMerge: Boolean = false,
    ) = PullRequest(
        repo = repo,
        number = number,
        title = title,
        author = "luke",
        url = "https://github.com/$repo/pull/$number",
        isDraft = false,
        apk = ApkBuild.Succeeded("https://github.com/$repo/releases/download/b-$number/app-debug.apk", commit),
        webUrl = null,
        autoMerge = autoMerge,
    )

    private fun viewModel(
        source: PullRequestSource,
        downloader: ApkDownloader,
        installer: ApkInstaller,
        tokens: TokenStore,
        mainBuilds: MainBuildSource = FakeMainBuilds(),
        display: DisplaySettings = FakeDisplaySettings(),
    ): HomeViewModel {
        val tracker = FakeTracker()
        return HomeViewModel(
            source,
            downloader,
            ApkDownloads(downloader, installer, tracker, CoroutineScope(dispatcher)),
            tracker,
            tokens,
            mainBuilds,
            display,
            NewAppCreations(FakeNewAppSource, CoroutineScope(dispatcher)),
            FakeNotesRepository(),
            WishlistCache(),
        )
    }

    private object FakeNewAppSource : NewAppSource {
        override fun create(name: String, stack: NewAppStack, isPrivate: Boolean, repoExists: Boolean): Flow<NewAppProgress> = emptyFlow()
    }

    private val repo = "LukeNeedham/FlagTutor"

    private fun apk(commit: String) = MainApk(commit, "https://example.com/main-build/app-debug.apk")

    /** Answers with [statuses] in turn, repeating the last; null stands for a repo without a main build. */
    private class FakeMainBuilds(var statuses: List<MainApk?> = listOf(null)) : MainBuildSource {
        var calls = 0
        var run: MainRun? = null
        override suspend fun status(repo: String) = statuses[minOf(calls++, statuses.size - 1)]
        override suspend fun running(repo: String) = run
    }

    /** Answers at once until [hold] is set, then only once [release] is completed. */
    private class HeldMainBuilds : MainBuildSource {
        var hold = false
        val release = CompletableDeferred<Unit>()
        override suspend fun status(repo: String): MainApk? {
            if (hold) release.await()
            return null
        }
    }

    private class FakeSource(var prs: List<PullRequest>, var repos: List<String> = emptyList()) : PullRequestSource {
        var failure: Exception? = null
        var cachedRepos: List<String> = emptyList()
        override fun cachedRepositories() = cachedRepos
        override suspend fun openPullRequests(): List<PullRequest> {
            failure?.let { throw it }
            return prs
        }
        override suspend fun repositories() = repos
        val mergeEvents = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 4)
        override val merges: Flow<String> = mergeEvents
    }

    private class FakeDownloader : ApkDownloader {
        val kept = mutableListOf<Set<String>>()
        val downloaded = mutableListOf<String>()
        override fun existing(fileName: String): File? = null
        override fun download(url: String, fileName: String, fromZip: Boolean): Flow<DownloadEvent> {
            downloaded += url
            return flowOf(DownloadEvent.Progress(5, 10), DownloadEvent.Done(File(fileName)))
        }
        override suspend fun prune(keep: Set<String>) { kept += keep }
    }

    private class FakeInstaller : ApkInstaller {
        val installed = mutableListOf<File>()
        override fun install(file: File): InstallLaunch {
            installed += file
            return InstallLaunch.Launched
        }
        override fun open(packageName: String) = true
    }

    private class FakeDisplaySettings(initial: Boolean = false) : DisplaySettings {
        private val state = MutableStateFlow(initial)
        override val showAutoMergePrs: StateFlow<Boolean> = state
        override fun setShowAutoMergePrs(show: Boolean) { state.value = show }
    }

    private class FakeTokenStore(initial: String? = null) : TokenStore {
        private val state = MutableStateFlow(initial)
        override val token: StateFlow<String?> = state
        override fun set(token: String?) { state.value = token }
    }

    private class FakeTracker : InstallTracker {
        override fun statusFor(repo: String, buildId: String) = InstallStatus.Unknown
        override fun packageNameFor(repo: String): String? = null
        override fun onDownloaded(repo: String, file: File) = Unit
        override fun onInstallStarted(repo: String, buildId: String) = Unit
        override fun confirmPending() = Unit
    }

    @Test
    fun autoMergePullRequestsAreHiddenUntilTheSettingIsOn() = runTest(dispatcher) {
        val source = FakeSource(listOf(pr(1), pr(2, autoMerge = true)))
        val display = FakeDisplaySettings()
        val viewModel = viewModel(source, FakeDownloader(), FakeInstaller(), FakeTokenStore(), display = display)
        advanceUntilIdle()
        assertEquals(listOf(1), viewModel.uiState.value.repos.single().pullRequests.map { it.pr.number })

        display.setShowAutoMergePrs(true)
        advanceUntilIdle()
        assertEquals(listOf(1, 2), viewModel.uiState.value.repos.single().pullRequests.map { it.pr.number })
    }

    @Test
    fun aPullRequestMergedFromItsPageLeavesTheListWithoutALoad() = runTest(dispatcher) {
        val source = FakeSource(listOf(pr(1), pr(2)))
        val viewModel = viewModel(source, FakeDownloader(), FakeInstaller(), FakeTokenStore())
        advanceUntilIdle()

        // GitHub is not asked again: its list still has both
        source.mergeEvents.tryEmit("$repo#1")
        advanceUntilIdle()

        assertEquals(listOf(2), viewModel.uiState.value.repos.single().pullRequests.map { it.pr.number })
    }

    @Test
    fun watchingPicksUpAMergeOnGithubWithoutASpinnerOrAnError() = runTest(dispatcher) {
        val source = FakeSource(listOf(pr(1), pr(2)))
        val viewModel = viewModel(source, FakeDownloader(), FakeInstaller(), FakeTokenStore())
        advanceUntilIdle()
        val states = mutableListOf<com.lukeneedham.apphub.ui.HomeUiState>()
        backgroundScope.launch(dispatcher) { viewModel.uiState.collect { states += it } }
        backgroundScope.launch(dispatcher) { viewModel.watch(intervalMs = 1_000) }
        advanceTimeBy(500)

        source.prs = listOf(pr(2))
        advanceTimeBy(1_000)

        assertEquals(listOf(2), viewModel.uiState.value.repos.single().pullRequests.map { it.pr.number })
        assertTrue(states.none { it.isLoading })
    }

    @Test
    fun whileABuildIsInProgressItPollsFasterThanOtherwise() = runTest(dispatcher) {
        val building = pr(1).copy(apk = ApkBuild.InProgress(commit = "abc1234", previousUrl = null))
        val source = FakeSource(listOf(building))
        val viewModel = viewModel(source, FakeDownloader(), FakeInstaller(), FakeTokenStore())
        advanceUntilIdle()
        backgroundScope.launch(dispatcher) { viewModel.watch(intervalMs = 10_000, fastIntervalMs = 1_000) }
        advanceTimeBy(500)

        source.prs = listOf(pr(1))
        advanceTimeBy(1_000)
        assertTrue(viewModel.uiState.value.repos.single().pullRequests.single().pr.apk is ApkBuild.Succeeded)
    }

    @Test
    fun withNothingOnItsWayItPollsAtTheSlowInterval() = runTest(dispatcher) {
        val source = FakeSource(listOf(pr(1)))
        val viewModel = viewModel(source, FakeDownloader(), FakeInstaller(), FakeTokenStore())
        advanceUntilIdle()
        backgroundScope.launch(dispatcher) { viewModel.watch(intervalMs = 10_000, fastIntervalMs = 1_000) }
        advanceTimeBy(500)

        source.prs = listOf(pr(1), pr(2))
        advanceTimeBy(2_000)
        assertEquals(listOf(1), viewModel.uiState.value.repos.single().pullRequests.map { it.pr.number })
    }

    @Test
    fun aPollAsksForTheMainBuildsOnlyOnEveryThirdLoad() = runTest(dispatcher) {
        val mainBuilds = FakeMainBuilds(listOf(apk("abc1234")))
        val viewModel = viewModel(FakeSource(listOf(pr(1))), FakeDownloader(), FakeInstaller(), FakeTokenStore(), mainBuilds)
        advanceUntilIdle()
        assertEquals(1, mainBuilds.calls)
        backgroundScope.launch(dispatcher) { viewModel.watch(intervalMs = 1_000) }

        // The polls at 1 s and 2 s leave the main builds alone
        advanceTimeBy(2_500)
        assertEquals(1, mainBuilds.calls)

        // The third one, at 3 s, asks for them again
        advanceTimeBy(1_000)
        assertEquals(2, mainBuilds.calls)
    }

    @Test
    fun aRefreshShowsTheChangedPullRequestsBeforeTheMainBuildsHaveLoaded() = runTest(dispatcher) {
        val source = FakeSource(listOf(pr(1)))
        val mainBuilds = HeldMainBuilds()
        val viewModel = viewModel(source, FakeDownloader(), FakeInstaller(), FakeTokenStore(), mainBuilds)
        advanceUntilIdle()

        mainBuilds.hold = true
        source.prs = listOf(pr(1), pr(2))
        viewModel.refresh()
        advanceUntilIdle()

        // The main builds are still loading, and the new pull request is already shown
        assertTrue(viewModel.uiState.value.isLoading)
        assertEquals(listOf(1, 2), viewModel.uiState.value.repos.single().pullRequests.map { it.pr.number })

        mainBuilds.release.complete(Unit)
        advanceUntilIdle()
        assertEquals(false, viewModel.uiState.value.isLoading)
    }

    @Test
    fun aFailedPollKeepsTheListAndShowsNoError() = runTest(dispatcher) {
        val source = FakeSource(listOf(pr(1)))
        val viewModel = viewModel(source, FakeDownloader(), FakeInstaller(), FakeTokenStore())
        advanceUntilIdle()
        backgroundScope.launch(dispatcher) { viewModel.watch(intervalMs = 1_000) }

        source.failure = java.io.IOException("offline")
        advanceTimeBy(1_500)

        assertEquals(listOf(1), viewModel.uiState.value.repos.single().pullRequests.map { it.pr.number })
        assertEquals(null, viewModel.uiState.value.error)
    }

    @Test
    fun groupsPullRequestsByRepo() = runTest(dispatcher) {
        val source = FakeSource(listOf(pr(1), pr(2), pr(3, repo = "LukeNeedham/Other")))
        val viewModel = viewModel(source, FakeDownloader(), FakeInstaller(), FakeTokenStore())
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf("LukeNeedham/FlagTutor", "LukeNeedham/Other"), state.repos.map { it.repo })
        assertEquals(listOf(1, 2), state.repos[0].pullRequests.map { it.pr.number })
    }

    @Test
    fun cachedReposShowBeforeTheLoadFinishes() = runTest(dispatcher) {
        val source = FakeSource(emptyList(), repos = listOf("LukeNeedham/Empty"))
        source.cachedRepos = listOf("LukeNeedham/Empty")
        val viewModel = viewModel(source, FakeDownloader(), FakeInstaller(), FakeTokenStore())

        // Nothing has run yet: the apps are there from the cache
        assertEquals(listOf("LukeNeedham/Empty"), viewModel.uiState.value.repos.map { it.repo })
    }

    @Test
    fun aProjectBeingCreatedShowsInTheListWhileItsRepoDoesNotExist() = runTest(dispatcher) {
        val creations = NewAppCreations(
            object : NewAppSource {
                override fun create(name: String, stack: NewAppStack, isPrivate: Boolean, repoExists: Boolean): Flow<NewAppProgress> =
                    kotlinx.coroutines.flow.flow { emit(NewAppProgress.Waiting); kotlinx.coroutines.awaitCancellation() }
            },
            CoroutineScope(dispatcher),
        )
        val source = FakeSource(listOf(pr(1, repo = "LukeNeedham/Other")), repos = listOf("LukeNeedham/Other"))
        val tracker = FakeTracker()
        val downloader = FakeDownloader()
        val viewModel = HomeViewModel(
            source, downloader, ApkDownloads(downloader, FakeInstaller(), tracker, CoroutineScope(dispatcher)), tracker,
            FakeTokenStore(), FakeMainBuilds(), FakeDisplaySettings(), creations,
            FakeNotesRepository(), WishlistCache(),
        )
        advanceUntilIdle()
        assertEquals(listOf("LukeNeedham/Other"), viewModel.uiState.value.repos.map { it.repo })

        creations.start("LyricTutor", NewAppStack.Kmp, false)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf("LukeNeedham/Other", "LukeNeedham/LyricTutor"), state.repos.map { it.repo })
        assertEquals("LyricTutor", state.repos.last().creation?.name)

        // Once the repo is listed, the real one replaces it
        source.repos = listOf("LukeNeedham/Other", "LukeNeedham/LyricTutor")
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(listOf("LukeNeedham/Other", "LukeNeedham/LyricTutor"), viewModel.uiState.value.repos.map { it.repo })
        assertNull(viewModel.uiState.value.repos.last().creation)
    }

    @Test
    fun aProjectThatIsCreatedIsAnAppLikeAnyOtherEvenBeforeTheListHasIt() = runTest(dispatcher) {
        val creations = NewAppCreations(
            object : NewAppSource {
                override fun create(name: String, stack: NewAppStack, isPrivate: Boolean, repoExists: Boolean): Flow<NewAppProgress> =
                    flowOf(NewAppProgress.Waiting, NewAppProgress.Done("LukeNeedham/LyricTutor", "run-url"))
            },
            CoroutineScope(dispatcher),
        )
        val source = FakeSource(emptyList(), repos = listOf("LukeNeedham/Other"))
        val tracker = FakeTracker()
        val downloader = FakeDownloader()
        val viewModel = HomeViewModel(
            source, downloader, ApkDownloads(downloader, FakeInstaller(), tracker, CoroutineScope(dispatcher)), tracker,
            FakeTokenStore(), FakeMainBuilds(listOf(apk("abc1234"))), FakeDisplaySettings(), creations,
            FakeNotesRepository(), WishlistCache(),
        )
        advanceUntilIdle()

        creations.start("LyricTutor", NewAppStack.Kmp, false)
        advanceUntilIdle()

        val section = viewModel.uiState.value.repos.single { it.repo == "LukeNeedham/LyricTutor" }
        assertNull(section.creation)
        assertTrue(section.pullRequests.isEmpty())
        assertEquals("abc1234", section.mainBuild!!.apk!!.commit)
    }

    @Test
    fun reposWithoutPullRequestsComeAfterThoseWithSome() = runTest(dispatcher) {
        val source = FakeSource(
            listOf(pr(1, repo = "LukeNeedham/Other")),
            repos = listOf("LukeNeedham/Empty", "LukeNeedham/Other", "LukeNeedham/AlsoEmpty"),
        )
        val viewModel = viewModel(source, FakeDownloader(), FakeInstaller(), FakeTokenStore())
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf("LukeNeedham/Other", "LukeNeedham/Empty", "LukeNeedham/AlsoEmpty"), state.repos.map { it.repo })
        assertEquals("https://github.com/LukeNeedham/Empty", state.repos[1].url)
        assertTrue(state.repos[1].pullRequests.isEmpty())
    }

    @Test
    fun mergedPullRequestsDisappearAndTheirFilesArePruned() = runTest(dispatcher) {
        val source = FakeSource(listOf(pr(1), pr(2)))
        val downloader = FakeDownloader()
        val viewModel = viewModel(source, downloader, FakeInstaller(), FakeTokenStore())
        advanceUntilIdle()

        source.prs = listOf(pr(2))
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(listOf(2), viewModel.uiState.value.repos.single().pullRequests.map { it.pr.number })
        assertEquals(setOf(pr(2).apkFileName), downloader.kept.last())
    }

    @Test
    fun downloadingThenOpensTheInstaller() = runTest(dispatcher) {
        val source = FakeSource(listOf(pr(1)))
        val downloader = FakeDownloader()
        val installer = FakeInstaller()
        val viewModel = viewModel(source, downloader, installer, FakeTokenStore())
        advanceUntilIdle()

        viewModel.download("LukeNeedham/FlagTutor#1")
        advanceUntilIdle()

        assertEquals(1, downloader.downloaded.size)
        assertEquals(1, installer.installed.size)
        val item = viewModel.uiState.value.repos.single().pullRequests.single()
        assertTrue(item.download is DownloadState.Downloaded)
    }

    @Test
    fun aNewerBuildIsNotShownAsAlreadyDownloaded() = runTest(dispatcher) {
        val source = FakeSource(listOf(pr(1, commit = "aaaaaaa")))
        val viewModel = viewModel(source, FakeDownloader(), FakeInstaller(), FakeTokenStore())
        advanceUntilIdle()
        viewModel.download("LukeNeedham/FlagTutor#1")
        advanceUntilIdle()

        source.prs = listOf(pr(1, commit = "bbbbbbb"))
        viewModel.refresh()
        advanceUntilIdle()

        val item = viewModel.uiState.value.repos.single().pullRequests.single()
        assertEquals(DownloadState.Idle, item.download)
    }

    @Test
    fun failedLoadShowsAnError() = runTest(dispatcher) {
        val source = object : PullRequestSource {
            override suspend fun openPullRequests(): List<PullRequest> = error("offline")
        }
        val viewModel = viewModel(source, FakeDownloader(), FakeInstaller(), FakeTokenStore())
        advanceUntilIdle()

        assertEquals("offline", viewModel.uiState.value.error)
    }

    @Test
    fun whileRebuildingThePreviousApkIsOfferedAsStale() {
        val previous = "https://github.com/LukeNeedham/FlagTutor/releases/download/b-1/app-debug.apk"
        val rebuilding = pr(1).copy(apk = ApkBuild.InProgress("newcommit", previous))

        val target = rebuilding.downloadableApk!!
        assertEquals(previous, target.url)
        assertTrue(target.isStale)
        assertEquals(null, rebuilding.copy(apk = ApkBuild.InProgress("newcommit", null)).downloadableApk)
        assertTrue(!pr(1).downloadableApk!!.isStale)
    }

    @Test
    fun changingTheTokenLoadsThePullRequestsAgain() = runTest(dispatcher) {
        val source = FakeSource(listOf(pr(1)))
        val tokens = FakeTokenStore()
        val viewModel = viewModel(source, FakeDownloader(), FakeInstaller(), tokens)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.repos.single().pullRequests.size)

        source.prs = listOf(pr(1), pr(2))
        tokens.set("github_pat_new")
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.repos.single().pullRequests.size)
    }

    @Test
    fun aRepoWithoutAMainBuildHasNone() = runTest(dispatcher) {
        val viewModel = viewModel(FakeSource(listOf(pr(1))), FakeDownloader(), FakeInstaller(), FakeTokenStore("github_pat_x"))
        advanceUntilIdle()

        assertEquals(null, viewModel.uiState.value.repos.single().mainBuild)
        assertEquals(MainLookup.Done, viewModel.uiState.value.repos.single().mainLookup)
    }

    @Test
    fun withoutATokenAnAppSaysItNeedsOne() = runTest(dispatcher) {
        val viewModel = viewModel(FakeSource(listOf(pr(1))), FakeDownloader(), FakeInstaller(), FakeTokenStore())
        advanceUntilIdle()

        assertEquals(MainLookup.NoToken, viewModel.uiState.value.repos.single().mainLookup)
    }

    @Test
    fun aRepoWhoseFirstMainBuildIsRunningShowsItWithNoApk() = runTest(dispatcher) {
        val mainBuilds = FakeMainBuilds().apply { run = MainRun("new5678", "https://example.com/run") }
        val viewModel = viewModel(FakeSource(listOf(pr(1))), FakeDownloader(), FakeInstaller(), FakeTokenStore(), mainBuilds)
        advanceUntilIdle()

        val main = viewModel.uiState.value.repos.single().mainBuild!!
        assertEquals(null, main.apk)
        assertEquals("new5678", main.building!!.commit)
    }

    @Test
    fun theMainBuildStaysWhileCiReplacesItsApk() = runTest(dispatcher) {
        val mainBuilds = FakeMainBuilds(listOf(apk("old1234"), null))
        val viewModel = viewModel(FakeSource(listOf(pr(1))), FakeDownloader(), FakeInstaller(), FakeTokenStore(), mainBuilds)
        advanceUntilIdle()
        mainBuilds.run = MainRun("new5678", null)

        viewModel.refresh()
        advanceUntilIdle()

        val main = viewModel.uiState.value.repos.single().mainBuild!!
        assertEquals("old1234", main.apk!!.commit)
        assertEquals("new5678", main.building!!.commit)
    }

    @Test
    fun aRunThatHasPublishedItsApkIsNoLongerBuilding() = runTest(dispatcher) {
        val mainBuilds = FakeMainBuilds(listOf(apk("new5678"))).apply { run = MainRun("new5678", null) }
        val viewModel = viewModel(FakeSource(listOf(pr(1))), FakeDownloader(), FakeInstaller(), FakeTokenStore(), mainBuilds)
        advanceUntilIdle()

        assertEquals(null, viewModel.uiState.value.repos.single().mainBuild!!.building)
    }

    @Test
    fun aRepoWithAMainBuildShowsItsLatestBuild() = runTest(dispatcher) {
        val mainBuilds = FakeMainBuilds(listOf(apk("abc1234")))
        val viewModel = viewModel(FakeSource(listOf(pr(1))), FakeDownloader(), FakeInstaller(), FakeTokenStore(), mainBuilds)
        advanceUntilIdle()

        val main = viewModel.uiState.value.repos.single().mainBuild!!
        assertEquals(MainPhase.Ready, main.phase)
        assertEquals("LukeNeedham_FlagTutor-main-abc1234.apk", main.offer!!.fileName)
    }

    @Test
    fun aRefreshShowsTheNewerMainBuildTheCiPublished() = runTest(dispatcher) {
        val mainBuilds = FakeMainBuilds(listOf(apk("old1234"), apk("new5678")))
        val viewModel = viewModel(FakeSource(listOf(pr(1))), FakeDownloader(), FakeInstaller(), FakeTokenStore(), mainBuilds)
        advanceUntilIdle()
        assertEquals("old1234", viewModel.uiState.value.repos.single().mainBuild!!.apk!!.commit)

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals("new5678", viewModel.uiState.value.repos.single().mainBuild!!.apk!!.commit)
    }

    @Test
    fun downloadingTheMainBuildDownloadsTheReleaseApkAndOpensTheInstaller() = runTest(dispatcher) {
        val mainBuilds = FakeMainBuilds(listOf(apk("abc1234")))
        val downloader = FakeDownloader()
        val installer = FakeInstaller()
        val viewModel = viewModel(FakeSource(listOf(pr(1))), downloader, installer, FakeTokenStore(), mainBuilds)
        advanceUntilIdle()

        viewModel.downloadMain(repo)
        advanceUntilIdle()

        assertEquals(listOf("https://example.com/main-build/app-debug.apk"), downloader.downloaded)
        assertEquals(1, installer.installed.size)
    }

    @Test
    fun theDownloadOfTheMainBuildSurvivesTheCleanUpOfFiles() = runTest(dispatcher) {
        val mainBuilds = FakeMainBuilds(listOf(apk("abc1234")))
        val downloader = FakeDownloader()
        val viewModel = viewModel(FakeSource(listOf(pr(1))), downloader, FakeInstaller(), FakeTokenStore(), mainBuilds)
        advanceUntilIdle()

        assertTrue("LukeNeedham_FlagTutor-main-abc1234.apk" in downloader.kept.last())
        assertTrue(pr(1).apkFileName in downloader.kept.last())
    }
}
