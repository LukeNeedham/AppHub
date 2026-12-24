package com.lukeneedham.apphub.domain

import kotlinx.coroutines.flow.Flow

/** The notes storage the repository reads and writes: in the app, the provider; in a test, a fake. */
interface NotesStore {
    /** Emits when any note changes. */
    val changes: Flow<Unit>

    suspend fun notesOfApp(repo: String): List<FeedbackNote>
    suspend fun updateText(repo: String, prNumber: Int?, noteId: String, text: String)
    suspend fun setStatus(repo: String, prNumber: Int?, noteId: String, status: FeedbackStatus, roundId: String?)
    suspend fun delete(repo: String, prNumber: Int?, noteId: String)
    suspend fun readImage(repo: String, prNumber: Int?, noteId: String, fileName: String): ByteArray?
}
