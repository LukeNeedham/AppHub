package com.lukeneedham.apphub.domain

import kotlinx.coroutines.flow.Flow

/** The notes storage the repository reads and writes: in the app, the provider; in a test, a fake. */
interface NotesStore {
    /** Emits when any note changes. */
    val changes: Flow<Unit>

    /** The notes of an app: those written with its [repo], and those written by one of its [appIds] without a repo (a build that did not know it). */
    suspend fun notesOfApp(repo: String, appIds: Set<String>): List<FeedbackNote>
    suspend fun updateText(repo: String, prNumber: Int?, noteId: String, text: String)
    suspend fun setStatus(repo: String, prNumber: Int?, noteId: String, status: FeedbackStatus)
    suspend fun setBranch(repo: String, prNumber: Int?, noteId: String, branch: String)
    suspend fun delete(repo: String, prNumber: Int?, noteId: String)
    suspend fun readImage(repo: String, prNumber: Int?, noteId: String, fileName: String): ByteArray?
}
