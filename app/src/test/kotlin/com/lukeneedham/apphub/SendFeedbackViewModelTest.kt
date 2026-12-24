package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.FeedbackSender
import com.lukeneedham.apphub.domain.MissingPermissionException
import com.lukeneedham.apphub.domain.TokenStore
import com.lukeneedham.apphub.ui.SendFeedbackViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class SendFeedbackViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeTokens(token: String?) : TokenStore {
        override val token: StateFlow<String?> = MutableStateFlow(token)
        override fun set(token: String?) = Unit
    }

    private val clock = Clock.fixed(Instant.parse("2026-12-24T15:30:00Z"), ZoneOffset.UTC)
    private val notes = listOf(feedbackNote("n1", components = listOf(feedbackComponent("n1", 1))), feedbackNote("n2", createdAt = 2))

    private fun viewModel(commits: FakeCommits = FakeCommits(), repository: FakeNotes = FakeNotes(notes), token: String? = "t") =
        SendFeedbackViewModel(FeedbackSender(repository, commits, clock), FakeTokens(token), clock)

    @Test
    fun listsExactlyTheNotesToSend() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.setNotes(notes + feedbackNote("n3", status = com.lukeneedham.apphub.domain.FeedbackStatus.Done))
        val state = viewModel.uiState.value
        assertEquals(listOf("n1", "n2"), state.items.map { it.id })
        assertEquals(2, state.items.first().imageCount)
        assertEquals(4, state.fileCount)
        assertEquals("LukeNeedham/FlagTutor, branch claude/fix", state.target)
        assertNull(state.blocked)
    }

    @Test
    fun notesOfTheMainBuildGoToANewBranch() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.setNotes(listOf(feedbackNote("n1", number = null)))
        assertNull(viewModel.uiState.value.blocked)
        assertEquals("LukeNeedham/FlagTutor, new branch claude/feedback-20261224-153000 from main", viewModel.uiState.value.target)
    }

    @Test
    fun notesOfTheMainBuildAndOfAPullRequestAreBlockedWithAReason() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.setNotes(listOf(feedbackNote("n1", number = null), feedbackNote("n2")))
        assertNotNull(viewModel.uiState.value.blocked)
        assertFalse(viewModel.uiState.value.canSend)
    }

    @Test
    fun aMissingTokenBlocksSendingAndSaysSo() = runTest(dispatcher) {
        val commits = FakeCommits()
        val viewModel = viewModel(commits, token = null)
        viewModel.setNotes(notes)
        viewModel.send()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.tokenMissing)
        assertTrue(commits.commits.isEmpty())
    }

    @Test
    fun sendingCommitsClosesTheSheetAndAsksToOpenClaude() = runTest(dispatcher) {
        val repository = FakeNotes(notes)
        val viewModel = viewModel(repository = repository)
        viewModel.setNotes(notes)
        viewModel.openSheet()
        viewModel.send()
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertFalse(state.isSheetOpen)
        assertFalse(state.isSending)
        assertTrue(state.launch!!.url.startsWith("https://claude.ai/code?repo="))
        assertTrue(state.launch!!.prompt.contains("PRs/claude/fix/feedback/n1/"))
        assertEquals(1, repository.markedSent.size)
        viewModel.onLaunched()
        assertNull(viewModel.uiState.value.launch)
    }

    @Test
    fun aFailedSendShowsTheErrorAndKeepsTheSheetAndNotes() = runTest(dispatcher) {
        val repository = FakeNotes(notes)
        val viewModel = viewModel(FakeCommits(MissingPermissionException()), repository)
        viewModel.setNotes(notes)
        viewModel.openSheet()
        viewModel.send()
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertTrue(state.isSheetOpen)
        assertTrue(state.error!!.contains("Contents: read and write"))
        assertNull(state.launch)
        assertTrue(repository.markedSent.isEmpty())
        assertTrue(state.canSend)
    }
}
