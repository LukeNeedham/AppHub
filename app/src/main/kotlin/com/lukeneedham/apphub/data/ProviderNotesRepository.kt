package com.lukeneedham.apphub.data

import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.domain.FeedbackStatus
import com.lukeneedham.apphub.domain.NotesRepository
import com.lukeneedham.apphub.domain.NotesStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/** The notes the apps wrote into the provider, as the screens need them. */
class ProviderNotesRepository(private val store: NotesStore) : NotesRepository {

    override fun notes(repo: String, prNumber: Int?): Flow<List<FeedbackNote>> =
        notesOfApp(repo).map { notes -> notes.filter { it.prNumber == prNumber } }

    override fun notesOfApp(repo: String): Flow<List<FeedbackNote>> =
        store.changes
            .onStart { emit(Unit) }
            .map { store.notesOfApp(repo).sortedByDescending { it.createdAt } }

    override suspend fun updateText(repo: String, prNumber: Int?, noteId: String, text: String) =
        store.updateText(repo, prNumber, noteId, text)

    override suspend fun delete(repo: String, prNumber: Int?, noteId: String) = store.delete(repo, prNumber, noteId)

    /** Only a note that is still open goes into a round. */
    override suspend fun markSent(repo: String, prNumber: Int?, noteIds: List<String>, roundId: String) {
        val open = store.notesOfApp(repo).filter { it.prNumber == prNumber && it.id in noteIds && it.status == FeedbackStatus.Open }
        open.forEach { store.setStatus(repo, prNumber, it.id, FeedbackStatus.Sent, roundId) }
    }

    override suspend fun markDone(repo: String, prNumber: Int?, roundId: String) {
        val sent = store.notesOfApp(repo).filter { it.prNumber == prNumber && it.status == FeedbackStatus.Sent && it.roundId == roundId }
        sent.forEach { store.setStatus(repo, prNumber, it.id, FeedbackStatus.Done, roundId) }
    }

    override suspend fun readImage(repo: String, prNumber: Int?, noteId: String, fileName: String): ByteArray? =
        store.readImage(repo, prNumber, noteId, fileName)
}
