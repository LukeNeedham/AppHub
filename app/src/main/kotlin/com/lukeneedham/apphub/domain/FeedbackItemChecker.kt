package com.lukeneedham.apphub.domain

import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/** Marks the sent notes of a PR `done` once their directory is gone from the PR's branch (the PR deleted it). */
class FeedbackItemChecker(
    private val notes: NotesRepository,
    private val source: FeedbackItemSource,
) {
    /** Checks every sent note of the PR [prNumber] of [repo]. A note that cannot be checked stays sent, and so do the others when one check fails. */
    suspend fun check(repo: String, prNumber: Int) = markGone(repo, prNumber, notes.notes(repo, prNumber).first())

    /** Checks every sent note of the app [repo], of the main build (sent on a branch of its own) and of every PR. */
    suspend fun checkApp(repo: String) {
        val all = notes.notesOfApp(repo).first()
        all.map { it.prNumber }.distinct().forEach { prNumber -> markGone(repo, prNumber, all.filter { it.prNumber == prNumber }) }
    }

    private suspend fun markGone(repo: String, prNumber: Int?, ofPr: List<FeedbackNote>) {
        val gone = mutableListOf<String>()
        for (note in ofPr) {
            val branch = note.branch ?: continue
            if (note.status != FeedbackStatus.Sent) continue
            try {
                if (source.exists(repo, branch, note.id) == false) gone += note.id
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not check feedback item ${note.id} of $repo#$prNumber", e)
            }
        }
        if (gone.isNotEmpty()) notes.markDone(repo, prNumber, gone)
    }
}
