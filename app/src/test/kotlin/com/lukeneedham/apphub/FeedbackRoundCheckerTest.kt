package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.FeedbackRoundChecker
import com.lukeneedham.apphub.domain.FeedbackStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class FeedbackRoundCheckerTest {
    private val repo = "LukeNeedham/FlagTutor"
    private fun sent(id: String, round: String) = feedbackNote(id, status = FeedbackStatus.Sent, roundId = round)

    @Test
    fun aRoundWhoseDirectoryIsGoneIsDone() = runTest {
        val notes = FakeNotes(listOf(sent("n1", "r1"), sent("n2", "r1")))
        FeedbackRoundChecker(notes, FakeRoundSource(exists = false)).check(repo, 2)
        assertEquals(listOf("r1"), notes.markedDone)
    }

    @Test
    fun aRoundThatIsStillThereStaysSent() = runTest {
        val notes = FakeNotes(listOf(sent("n1", "r1")))
        FeedbackRoundChecker(notes, FakeRoundSource(exists = true)).check(repo, 2)
        assertTrue(notes.markedDone.isEmpty())
    }

    @Test
    fun anUnknownAnswerLeavesTheRoundSent() = runTest {
        val notes = FakeNotes(listOf(sent("n1", "r1")))
        FeedbackRoundChecker(notes, FakeRoundSource(exists = null)).check(repo, 2)
        assertTrue(notes.markedDone.isEmpty())
    }

    @Test
    fun eachRoundIsAskedOnceAndOpenAndDoneNotesAreNotChecked() = runTest {
        val notes = FakeNotes(
            listOf(sent("n1", "r1"), sent("n2", "r1"), sent("n3", "r2"), feedbackNote("n4"), feedbackNote("n5", status = FeedbackStatus.Done, roundId = "r0")),
        )
        val source = FakeRoundSource(exists = true)
        FeedbackRoundChecker(notes, source).check(repo, 2)
        assertEquals(listOf("claude/fix/r1", "claude/fix/r2"), source.asked)
    }

    @Test
    fun aFailureDoesNotThrow() = runTest {
        val notes = FakeNotes(listOf(sent("n1", "r1")))
        FeedbackRoundChecker(notes, FakeRoundSource(failure = IOException("offline"))).check(repo, 2)
        assertTrue(notes.markedDone.isEmpty())
    }
}
