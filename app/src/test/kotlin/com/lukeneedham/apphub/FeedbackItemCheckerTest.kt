package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.FeedbackItemChecker
import com.lukeneedham.apphub.domain.FeedbackStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class FeedbackItemCheckerTest {
    private val repo = "LukeNeedham/FlagTutor"
    private fun sent(id: String) = feedbackNote(id, status = FeedbackStatus.Sent)

    @Test
    fun itemsWhoseDirectoryIsGoneAreDoneTogether() = runTest {
        val notes = FakeNotes(listOf(sent("n1"), sent("n2")))
        FeedbackItemChecker(notes, FakeRoundSource(exists = false)).check(repo, 2)
        assertEquals(listOf("n1", "n2"), notes.markedDone)
    }

    @Test
    fun theWholeAppIsCheckedPerPullRequestAndForTheMainBuild() = runTest {
        val mainSent = feedbackNote("m1", number = null).copy(branch = "claude/feedback-1", status = FeedbackStatus.Sent)
        val notes = FakeNotes(listOf(sent("n1"), mainSent, feedbackNote("n2", number = null)))
        val source = FakeRoundSource(exists = false)
        FeedbackItemChecker(notes, source).checkApp(repo)
        assertEquals(setOf("claude/fix/n1", "claude/feedback-1/m1"), source.asked.toSet())
        assertEquals(setOf("n1", "m1"), notes.markedDone.toSet())
    }

    @Test
    fun onlyTheItemsThatAreGoneAreDone() = runTest {
        val notes = FakeNotes(listOf(sent("n1"), sent("n2")))
        val source = object : com.lukeneedham.apphub.domain.FeedbackItemSource {
            override suspend fun exists(repo: String, branch: String, noteId: String) = noteId == "n2"
        }
        FeedbackItemChecker(notes, source).check(repo, 2)
        assertEquals(listOf("n1"), notes.markedDone)
    }

    @Test
    fun anItemThatIsStillThereStaysSent() = runTest {
        val notes = FakeNotes(listOf(sent("n1")))
        FeedbackItemChecker(notes, FakeRoundSource(exists = true)).check(repo, 2)
        assertTrue(notes.markedDone.isEmpty())
    }

    @Test
    fun anUnknownAnswerLeavesTheItemSent() = runTest {
        val notes = FakeNotes(listOf(sent("n1")))
        FeedbackItemChecker(notes, FakeRoundSource(exists = null)).check(repo, 2)
        assertTrue(notes.markedDone.isEmpty())
    }

    @Test
    fun onlySentNotesAreAsked() = runTest {
        val notes = FakeNotes(listOf(sent("n1"), feedbackNote("n2"), feedbackNote("n3", status = FeedbackStatus.Done)))
        val source = FakeRoundSource(exists = true)
        FeedbackItemChecker(notes, source).check(repo, 2)
        assertEquals(listOf("claude/fix/n1"), source.asked)
    }

    @Test
    fun aFailureDoesNotThrow() = runTest {
        val notes = FakeNotes(listOf(sent("n1")))
        FeedbackItemChecker(notes, FakeRoundSource(failure = IOException("offline"))).check(repo, 2)
        assertTrue(notes.markedDone.isEmpty())
    }
}
