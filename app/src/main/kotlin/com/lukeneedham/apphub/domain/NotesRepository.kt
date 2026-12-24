package com.lukeneedham.apphub.domain

interface NotesRepository {
    /** The notes of one PR (prNumber null = the main build), newest first, updating as they change. */
    fun notes(repo: String, prNumber: Int?): kotlinx.coroutines.flow.Flow<List<FeedbackNote>>

    /** All the notes of an app, every PR. */
    fun notesOfApp(repo: String): kotlinx.coroutines.flow.Flow<List<FeedbackNote>>

    suspend fun updateText(repo: String, prNumber: Int?, noteId: String, text: String)
    suspend fun delete(repo: String, prNumber: Int?, noteId: String)
    suspend fun markSent(repo: String, prNumber: Int?, noteIds: List<String>, roundId: String)
    suspend fun markDone(repo: String, prNumber: Int?, roundId: String)

    /** The PNG of a note's image, or null when it is not there. */
    suspend fun readImage(repo: String, prNumber: Int?, noteId: String, fileName: String): ByteArray?
}
