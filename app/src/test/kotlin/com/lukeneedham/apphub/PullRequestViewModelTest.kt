package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.ApkBuild
import com.lukeneedham.apphub.domain.ApkDownloader
import com.lukeneedham.apphub.domain.ApkInstaller
import com.lukeneedham.apphub.domain.DownloadEvent
import com.lukeneedham.apphub.domain.DownloadState
import com.lukeneedham.apphub.domain.FeedbackItemChecker
import com.lukeneedham.apphub.domain.FeedbackStatus
import com.lukeneedham.apphub.domain.InstallLaunch
import com.lukeneedham.apphub.domain.InstallStatus
import com.lukeneedham.apphub.domain.InstallTracker
import com.lukeneedham.apphub.domain.CiStatus
import com.lukeneedham.apphub.domain.CiStatusSource
import com.lukeneedham.apphub.domain.MergeRefusedException
import com.lukeneedham.apphub.domain.MergeSource
import com.lukeneedham.apphub.domain.PullRequest
import com.lukeneedham.apphub.domain.PullRequestSource
import com.lukeneedham.apphub.domain.PullRequestState
import com.lukeneedham.apphub.domain.TestProgress
import com.lukeneedham.apphub.domain.testStepKey
import com.lukeneedham.apphub.ui.ApkDownloads
import com.lukeneedham.apphub.ui.PullRequestViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class PullRequestViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val repo = "LukeNeedham/FlagTutor"

    private fun pr(number: Int, testSteps: List<String> = emptyList(), branch: String? = null) = PullRequest(
        repo = repo,
        number = number,
        title = "PR $number",
        author = "luke",
        url = "https://github.com/$repo/pull/$number",
        isDraft = false,
        apk = ApkBuild.Succeeded("https://github.com/$repo/releases/download/b-$number/app-debug.apk", "abc1234"),
        webUrl = null,
        description = "About PR $number",
        testSteps = testSteps,
        branch = branch,
    )

    private class FakeSource(
        var prs: List<PullRequest>,
        var saved: List<PullRequest> = emptyList(),
        var other: List<PullRequest> = emptyList(),
    ) : PullRequestSource {
        override suspend fun openPullRequests() = prs
        override suspend fun find(repo: String, number: Int) = other.firstOrNull { it.repo == repo && it.number == number }
        override fun cached() = saved
        val markedMerged = mutableListOf<String>()
        override fun markMerged(repo: String, number: Int) { markedMerged += "$repo#$number" }
    }

    private class FakeProgress : TestProgress {
        val done = mutableMapOf<String, MutableSet<String>>()
        override fun doneSteps(repo: String, number: Int): Set<String> = done["$repo#$number"].orEmpty().toSet()
        override fun setDone(repo: String, number: Int, step: String, done: Boolean) {
            val keys = this.done.getOrPut("$repo#$number") { mutableSetOf() }
            if (done) keys += testStepKey(step) else keys -= testStepKey(step)
        }
    }

    private class FakeDownloader : ApkDownloader {
        val downloaded = mutableListOf<String>()
        override fun existing(fileName: String): File? = null
        override fun download(url: String, fileName: String, fromZip: Boolean): Flow<DownloadEvent> {
            downloaded += url
            return flowOf(DownloadEvent.Done(File(fileName)))
        }
        override suspend fun prune(keep: Set<String>) = Unit
    }

    private class FakeInstaller : ApkInstaller {
        val installed = mutableListOf<File>()
        override fun install(file: File): InstallLaunch {
            installed += file
            return InstallLaunch.Launched
        }
        override fun open(packageName: String) = true
    }

    private class FakeMerger(var failure: Exception? = null) : MergeSource {
        val merged = mutableListOf<Int>()
        override suspend fun merge(repo: String, number: Int) {
            failure?.let { throw it }
            merged += number
        }
    }

    private class FakeCi(var status: CiStatus) : CiStatusSource {
        override suspend fun status(repo: String, number: Int) = status
    }

    private class FakeTracker : InstallTracker {
        override fun statusFor(repo: String, buildId: String) = InstallStatus.Unknown
        override fun packageNameFor(repo: String): String? = null
        override fun onDownloaded(repo: String, file: File) = Unit
        override fun onInstallStarted(repo: String, buildId: String) = Unit
        override fun confirmPending() = Unit
    }

    private class FakeDemoTests : com.lukeneedham.apphub.domain.DemoTestSource {
        override suspend fun urlOf(repo: String, branch: String, test: String) = "https://github.com/$repo/blob/$branch/$test"
    }

    private fun viewModel(
        number: Int,
        source: PullRequestSource,
        downloader: ApkDownloader = FakeDownloader(),
        installer: ApkInstaller = FakeInstaller(),
        merger: MergeSource = FakeMerger(),
        ci: CiStatusSource = FakeCi(CiStatus.Passed),
        progress: TestProgress = FakeProgress(),
        feedbackItems: FeedbackItemChecker = FeedbackItemChecker(FakeNotes(), FakeRoundSource()),
    ): PullRequestViewModel {
        val tracker = FakeTracker()
        val downloads = ApkDownloads(downloader, installer, tracker, CoroutineScope(dispatcher))
        return PullRequestViewModel(repo, number, source, downloads, tracker, merger, ci, progress, com.lukeneedham.apphub.data.FakeNotesRepository(), feedbackItems, FakeDemoTests())
    }

    @Test
    fun showsThePullRequestWithItsDescription() = runTest(dispatcher) {
        val viewModel = viewModel(2, FakeSource(listOf(pr(1), pr(2))))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.item?.pr?.number)
        assertEquals("About PR 2", state.item?.pr?.description)
        assertTrue(!state.isLoading)
        assertTrue(!state.notFound)
    }

    @Test
    fun theDemosOfThePullRequestAreOnThePage() = runTest(dispatcher) {
        val clip = com.lukeneedham.apphub.domain.PullRequestDemo("A.b", "One", "https://x/1.mp4", 5)
        val ready = pr(1).copy(demos = com.lukeneedham.apphub.domain.PullRequestDemos(listOf(clip)))
        val recording = pr(2).copy(demos = com.lukeneedham.apphub.domain.PullRequestDemos(recording = true))
        val source = FakeSource(listOf(ready, recording, pr(3)))

        val withClip = viewModel(1, source)
        val whileRecording = viewModel(2, source)
        val without = viewModel(3, source)
        advanceUntilIdle()

        assertEquals(listOf(clip), withClip.uiState.value.demos.clips)
        assertTrue(!withClip.uiState.value.demos.recording)
        assertTrue(whileRecording.uiState.value.demos.recording)
        assertTrue(whileRecording.uiState.value.demos.clips.isEmpty())
        assertTrue(without.uiState.value.demos.isEmpty)
    }

    @Test
    fun theTestOfADemoIsLookedUpOnTheBranchOfThePr() = runTest(dispatcher) {
        val withBranch = viewModel(1, FakeSource(listOf(pr(1, branch = "claude/demo"))))
        val withoutBranch = viewModel(2, FakeSource(listOf(pr(2))))
        advanceUntilIdle()

        assertEquals("https://github.com/$repo/blob/claude/demo/A.b", withBranch.demoTestUrl("A.b"))
        assertEquals("https://github.com/$repo/pull/2", withoutBranch.demoTestUrl("A.b"))
    }

    @Test
    fun theSavedPullRequestShowsWhileTheListLoads() = runTest(dispatcher) {
        val viewModel = viewModel(2, FakeSource(listOf(pr(2)), saved = listOf(pr(2))))
        assertEquals(2, viewModel.uiState.value.item?.pr?.number)
        assertTrue(viewModel.uiState.value.isLoading)
        advanceUntilIdle()
        assertTrue(!viewModel.uiState.value.isLoading)
    }

    @Test
    fun aPullRequestThatIsNotOpenIsNotFound() = runTest(dispatcher) {
        val viewModel = viewModel(9, FakeSource(listOf(pr(1))))
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.item)
        assertTrue(viewModel.uiState.value.notFound)
    }

    @Test
    fun aFailedLoadKeepsTheSavedPullRequestAndShowsTheError() = runTest(dispatcher) {
        val source = object : PullRequestSource {
            override suspend fun openPullRequests(): List<PullRequest> = error("offline")
            override fun cached() = listOf(pr(2))
        }
        val viewModel = viewModel(2, source)
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.item)
        assertEquals("offline", viewModel.uiState.value.error)
        assertTrue(!viewModel.uiState.value.notFound)
    }

    @Test
    fun downloadingThenOpensTheInstaller() = runTest(dispatcher) {
        val downloader = FakeDownloader()
        val installer = FakeInstaller()
        val viewModel = viewModel(2, FakeSource(listOf(pr(2))), downloader, installer)
        advanceUntilIdle()

        viewModel.download()
        advanceUntilIdle()

        assertEquals(1, downloader.downloaded.size)
        assertEquals(1, installer.installed.size)
        assertTrue(viewModel.uiState.value.item?.download is DownloadState.Downloaded)
    }

    @Test
    fun mergeMergesThePullRequestAndMarksItMerged() = runTest(dispatcher) {
        val merger = FakeMerger()
        val source = FakeSource(listOf(pr(2)))
        val viewModel = viewModel(2, source, merger = merger)
        advanceUntilIdle()

        viewModel.merge()
        advanceUntilIdle()

        assertEquals(listOf(2), merger.merged)
        // Remembered, with no reload that GitHub's lagging list could contradict
        assertEquals(listOf("$repo#2"), source.markedMerged)
        assertEquals(PullRequestState.Merged, viewModel.uiState.value.item?.pr?.state)
        assertTrue(viewModel.uiState.value.merged)
        assertNull(viewModel.uiState.value.mergeError)
    }

    @Test
    fun aMergedPullRequestStillOpensAsMerged() = runTest(dispatcher) {
        val merged = pr(2).copy(state = PullRequestState.Merged)
        val viewModel = viewModel(2, FakeSource(emptyList(), other = listOf(merged)))
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.item)
        assertTrue(viewModel.uiState.value.merged)
        assertTrue(!viewModel.uiState.value.notFound)
    }

    @Test
    fun aRefusedMergeShowsItsReason() = runTest(dispatcher) {
        val merger = FakeMerger(MergeRefusedException("Merge conflict"))
        val viewModel = viewModel(2, FakeSource(listOf(pr(2))), merger = merger)
        advanceUntilIdle()

        viewModel.merge()
        advanceUntilIdle()

        assertEquals("Merge conflict", viewModel.uiState.value.mergeError)
        assertTrue(!viewModel.uiState.value.merged)
        assertTrue(!viewModel.uiState.value.isMerging)
    }

    @Test
    fun showsTheCiStatusOfThePullRequest() = runTest(dispatcher) {
        val viewModel = viewModel(2, FakeSource(listOf(pr(2))), ci = FakeCi(CiStatus.Failed(listOf("android / build"))))
        advanceUntilIdle()

        assertEquals(CiStatus.Failed(listOf("android / build")), viewModel.uiState.value.ci)
    }

    @Test
    fun aTickedTestStepStaysTickedWhileItsTextIsTheSame() = runTest(dispatcher) {
        val progress = FakeProgress()
        val source = FakeSource(listOf(pr(2, listOf("Open the app", "Tap the circle"))))
        val viewModel = viewModel(2, source, progress = progress)
        advanceUntilIdle()
        assertEquals(listOf(false, false), viewModel.uiState.value.testSteps.map { it.done })

        viewModel.setStepDone("Tap the circle", true)
        assertEquals(listOf(false, true), viewModel.uiState.value.testSteps.map { it.done })

        // The PR is updated: the second step is the same, the first is new, and the order changed
        source.prs = listOf(pr(2, listOf("Tap the circle", "Open the app, then wait")))
        viewModel.refresh()
        advanceUntilIdle()
        val steps = viewModel.uiState.value.testSteps
        assertEquals(listOf("Tap the circle", "Open the app, then wait"), steps.map { it.text })
        assertEquals(listOf(true, false), steps.map { it.done })
    }

    @Test
    fun aTestStepThatIsNotOfThePullRequestCannotBeTicked() = runTest(dispatcher) {
        val progress = FakeProgress()
        val viewModel = viewModel(2, FakeSource(listOf(pr(2, listOf("Open the app")))), progress = progress)
        advanceUntilIdle()

        viewModel.setStepDone("Something else", true)

        assertTrue(progress.done.isEmpty())
    }

    @Test
    fun aTestStepCanBeUnticked() = runTest(dispatcher) {
        val viewModel = viewModel(2, FakeSource(listOf(pr(2, listOf("Open the app")))))
        advanceUntilIdle()

        viewModel.setStepDone("Open the app", true)
        viewModel.setStepDone("Open the app", false)

        assertEquals(listOf(false), viewModel.uiState.value.testSteps.map { it.done })
    }

    @Test
    fun refreshMarksAFeedbackItemDoneWhenItsDirectoryIsGone() = runTest(dispatcher) {
        val notes = FakeNotes(listOf(feedbackNote("n1", number = 2, status = FeedbackStatus.Sent)))
        val source = FakeRoundSource(exists = false)
        viewModel(2, FakeSource(listOf(pr(2))), feedbackItems = FeedbackItemChecker(notes, source))
        advanceUntilIdle()
        assertEquals(listOf("n1"), notes.markedDone)
    }

    @Test
    fun aFailingFeedbackCheckDoesNotBreakThePage() = runTest(dispatcher) {
        val notes = FakeNotes(listOf(feedbackNote("n1", number = 2, status = FeedbackStatus.Sent)))
        val viewModel = viewModel(2, FakeSource(listOf(pr(2))), feedbackItems = FeedbackItemChecker(notes, FakeRoundSource(failure = java.io.IOException("offline"))))
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.error)
        assertTrue(notes.markedDone.isEmpty())
    }
}
