package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.ApkBuild
import com.lukeneedham.apphub.domain.PullRequest
import com.lukeneedham.apphub.domain.PullRequestDemo
import com.lukeneedham.apphub.domain.PullRequestDemos
import com.lukeneedham.apphub.domain.PullRequestSource
import com.lukeneedham.apphub.ui.DemoPlayerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DemoPlayerViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val repo = "LukeNeedham/FlagTutor"
    private val one = PullRequestDemo("A.b", "One", "https://x/1.mp4", 5)
    private val two = PullRequestDemo("A.c", "Two", "https://x/2.mp4", 8)

    private fun pr(demos: PullRequestDemos) = PullRequest(
        repo = repo, number = 3, title = "PR", author = "luke", url = "https://github.com/$repo/pull/3", isDraft = false,
        apk = ApkBuild.Succeeded("https://x/app.apk", "abc1234"), webUrl = null, demos = demos,
    )

    private class Source(val open: List<PullRequest>, val saved: List<PullRequest> = emptyList(), val fails: Boolean = false) : PullRequestSource {
        override suspend fun openPullRequests(): List<PullRequest> = if (fails) error("offline") else open
        override fun cached() = saved
    }

    @Test
    fun theSavedPullRequestHasTheClipFromTheFirstFrame() = runTest(dispatcher) {
        val viewModel = DemoPlayerViewModel(repo, 3, 1, Source(open = emptyList(), saved = listOf(pr(PullRequestDemos(listOf(one, two))))))
        assertEquals(two, viewModel.uiState.value.clip)
        advanceUntilIdle()
        // The list has no such PR any more, the clip stays
        assertEquals(two, viewModel.uiState.value.clip)
        assertTrue(!viewModel.uiState.value.missing)
    }

    @Test
    fun theLoadedPullRequestGivesTheClip() = runTest(dispatcher) {
        val viewModel = DemoPlayerViewModel(repo, 3, 0, Source(open = listOf(pr(PullRequestDemos(listOf(one))))))
        advanceUntilIdle()
        assertEquals(one, viewModel.uiState.value.clip)
    }

    @Test
    fun aClipThatIsNotThereIsMissing() = runTest(dispatcher) {
        val viewModel = DemoPlayerViewModel(repo, 3, 5, Source(open = listOf(pr(PullRequestDemos(listOf(one))))))
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.clip)
        assertTrue(viewModel.uiState.value.missing)
    }

    @Test
    fun aFailedLoadWithoutASavedClipIsMissing() = runTest(dispatcher) {
        val viewModel = DemoPlayerViewModel(repo, 3, 0, Source(open = emptyList(), fails = true))
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.missing)
    }
}
