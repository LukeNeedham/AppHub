package com.lukeneedham.apphub.domain

import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import java.time.Clock

/** Sends notes as feedback items: commits one directory per note to the PR's branch (or to a new branch for notes of the main build) in one commit, then marks the notes as sent. */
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
            createFrom = plan.createFrom,
        )
        var notMarked = false
        val prNumber = plan.notes.first().prNumber
        try {
            // A note of the main build learns its branch here: that is where AppHub looks to see that it was dealt with
            if (plan.createFrom != null) notes.setBranch(plan.repo, prNumber, plan.notes.map { it.id }, plan.branch)
            notes.markSent(plan.repo, prNumber, plan.notes.map { it.id })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The items are on the branch: they must not be reported as failed, or the tester would send them twice
            Logger.e("Feedback items of ${plan.repo} are committed but its notes could not be marked as sent", e)
            notMarked = true
        }
        val ids = plan.notes.map { it.id }
        val newBranch = plan.createFrom != null
        return SentItems(FeedbackRound.prompt(plan.branch, ids, newBranch), FeedbackRound.url(plan.repo, plan.branch, ids, newBranch), notMarked)
    }
}
