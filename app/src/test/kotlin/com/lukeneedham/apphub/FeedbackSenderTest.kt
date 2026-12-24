package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.FeedbackPlan
import com.lukeneedham.apphub.domain.FeedbackRound
import com.lukeneedham.apphub.domain.FeedbackSender
import com.lukeneedham.apphub.domain.MissingPermissionException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class FeedbackSenderTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-24T15:30:00Z"), ZoneOffset.UTC)
    private val notes = listOf(feedbackNote("n1", components = listOf(feedbackComponent("n1", 1))), feedbackNote("n2", createdAt = 2))
    private val plan = FeedbackRound.plan(notes) as FeedbackPlan.Ready
    private val png = byteArrayOf(1, 2, 3)

    @Test
    fun commitsTheWholeRoundInOneCommitAndMarksTheNotesSent() = runTest {
        val repository = FakeNotes(notes, images = mapOf("n1-c1.png" to png, "n1-c1-screen.png" to png))
        val commits = FakeCommits()
        val round = FeedbackSender(repository, commits, clock).send(plan)

        assertEquals("20261224-153000", round.roundId)
        assertEquals(1, commits.commits.size)
        val (branch, files, message) = commits.commits.single()
        assertEquals("claude/fix", branch)
        val dir = "PRs/claude/fix/feedback/20261224-153000/"
        assertEquals(listOf("n1.md", "n1-c1.png", "n1-c1-screen.png", "n2.md").map { dir + it }, files.map { it.name })
        assertEquals("Add feedback round 20261224-153000 (2 notes)", message)
        assertTrue(files[1].bytes.contentEquals(png))
        assertEquals(listOf(listOf("n1", "n2") to "20261224-153000"), repository.markedSent)
        assertEquals(FeedbackRound.prompt("LukeNeedham/FlagTutor", "claude/fix", "20261224-153000"), round.prompt)
        assertFalse(round.notMarked)
    }

    @Test
    fun aFailedCommitLeavesTheNotesOpen() = runTest {
        val repository = FakeNotes(notes)
        val result = runCatching { FeedbackSender(repository, FakeCommits(MissingPermissionException()), clock).send(plan) }
        assertTrue(result.exceptionOrNull() is MissingPermissionException)
        assertTrue(repository.markedSent.isEmpty())
    }

    @Test
    fun anImageThatCannotBeReadIsLeftOutOfTheRound() = runTest {
        val commits = FakeCommits()
        FeedbackSender(FakeNotes(notes, images = mapOf("n1-c1.png" to png)), commits, clock).send(plan)
        val files = commits.commits.single().second
        assertEquals(3, files.size)
        val markdown = String(files.first().bytes)
        assertTrue(markdown.contains("![](n1-c1.png)"))
        assertFalse(markdown.contains("screen"))
    }

    @Test
    fun aCommittedRoundIsNotReportedAsFailedWhenTheNotesCannotBeMarked() = runTest {
        val round = FeedbackSender(FakeNotes(notes, markSentFailure = IllegalStateException("db")), FakeCommits(), clock).send(plan)
        assertTrue(round.notMarked)
    }
}
