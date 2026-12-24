package com.lukeneedham.apphub.domain

import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import java.time.Clock

/** Sends the open notes of a PR as one feedback round: commits its files to the PR's branch, then marks the notes as sent. */
class FeedbackSender(
    private val notes: NotesRepository,
    private val commits: FeedbackCommitSource,
    private val clock: Clock,
) {
    /**
     * Sends [plan]. When it throws nothing was committed and every note is still open (the exceptions are those of [FeedbackCommitSource]).
     * A note whose image cannot be read is sent without that image.
     */
    suspend fun send(plan: FeedbackPlan.Ready): SentRound {
        val roundId = FeedbackRound.id(clock)
        val sentAt = clock.instant()
        val directory = FeedbackRound.directory(plan.branch, roundId)
        val files = mutableListOf<RoundFile>()
        for (note in plan.notes) {
            val images = mutableMapOf<String, ByteArray>()
            for (name in FeedbackRound.imageNames(note)) {
                notes.readImage(plan.repo, note.prNumber, note.id, name)?.let { images[name] = it }
            }
            files += RoundFile(FeedbackRound.noteFileName(note), FeedbackRound.render(note, sentAt, images.keys).toByteArray(Charsets.UTF_8))
            images.forEach { (name, bytes) -> files += RoundFile(name, bytes) }
        }
        val count = plan.notes.size
        commits.commit(
            plan.repo,
            plan.branch,
            files.map { RoundFile(directory + it.name, it.bytes) },
            "Add feedback round $roundId ($count ${if (count == 1) "note" else "notes"})",
        )
        var notMarked = false
        try {
            notes.markSent(plan.repo, plan.notes.first().prNumber, plan.notes.map { it.id }, roundId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The round is on the branch: it must not be reported as failed, or the tester would send it twice
            Logger.e("Feedback round $roundId is committed but its notes could not be marked as sent", e)
            notMarked = true
        }
        return SentRound(roundId, FeedbackRound.prompt(plan.repo, plan.branch, roundId), FeedbackRound.url(plan.repo, plan.branch, roundId), notMarked)
    }
}
