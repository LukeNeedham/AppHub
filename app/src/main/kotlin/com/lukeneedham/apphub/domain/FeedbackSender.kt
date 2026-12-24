package com.lukeneedham.apphub.domain

import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import java.time.Clock

/** Sends notes of a PR as feedback items: commits one directory per note to the PR's branch in one commit, then marks the notes as sent. */
class FeedbackSender(
    private val notes: NotesRepository,
    private val commits: FeedbackCommitSource,
    private val clock: Clock,
) {
    /**
     * Sends [plan]. When it throws nothing was committed and every note keeps its status (the exceptions are those of [FeedbackCommitSource]).
     * A note whose image cannot be read is sent without that image.
     */
    suspend fun send(plan: FeedbackPlan.Ready): SentItems {
        val sentAt = clock.instant()
        val files = mutableListOf<CommitFile>()
        for (note in plan.notes) {
            val images = mutableMapOf<String, ByteArray>()
            for (name in FeedbackRound.imageNames(note)) {
                notes.readImage(plan.repo, note.prNumber, note.id, name)?.let { images[name] = it }
            }
            // A note sent again replaces its directory's files; the directory name is the note id
            val directory = FeedbackRound.directory(plan.branch, note.id)
            files += CommitFile(directory + FeedbackRound.NOTE_FILE, FeedbackRound.render(note, sentAt, images.keys).toByteArray(Charsets.UTF_8))
            images.forEach { (name, bytes) -> files += CommitFile(directory + name, bytes) }
        }
        val count = plan.notes.size
        commits.commit(
            plan.repo,
            plan.branch,
            files,
            "Add $count feedback ${if (count == 1) "item" else "items"}",
        )
        var notMarked = false
        try {
            notes.markSent(plan.repo, plan.notes.first().prNumber, plan.notes.map { it.id })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The items are on the branch: they must not be reported as failed, or the tester would send them twice
            Logger.e("Feedback items of ${plan.repo} are committed but its notes could not be marked as sent", e)
            notMarked = true
        }
        val ids = plan.notes.map { it.id }
        return SentItems(FeedbackRound.prompt(plan.branch, ids), FeedbackRound.url(plan.repo, plan.branch, ids), notMarked)
    }
}
