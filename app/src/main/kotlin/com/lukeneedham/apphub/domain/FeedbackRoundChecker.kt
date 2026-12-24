package com.lukeneedham.apphub.domain

import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/** Marks the notes of a PR `done` once the directory of their round is gone from the PR's branch (the PR deleted it). */
class FeedbackRoundChecker(
    private val notes: NotesRepository,
    private val source: FeedbackRoundSource,
) {
    /** Checks every sent round of the PR [prNumber] of [repo]. A round that cannot be checked is left as it is, and so are the others when one fails. */
    suspend fun check(repo: String, prNumber: Int) {
        val rounds = notes.notes(repo, prNumber).first()
            .filter { it.status == FeedbackStatus.Sent && it.roundId != null && it.branch != null }
            .groupBy { it.roundId!! to it.branch!! }
            .keys
        for ((roundId, branch) in rounds) {
            try {
                if (source.exists(repo, branch, roundId) == false) notes.markDone(repo, prNumber, roundId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not check feedback round $roundId of $repo#$prNumber", e)
            }
        }
    }
}
