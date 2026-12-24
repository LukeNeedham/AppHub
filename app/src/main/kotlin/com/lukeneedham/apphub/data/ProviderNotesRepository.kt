package com.lukeneedham.apphub.data

import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.domain.FeedbackStatus
import com.lukeneedham.apphub.domain.NotesRepository
import com.lukeneedham.apphub.domain.NotesStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/**
 * The notes the apps wrote into the provider, as the screens need them. A build that does not know its repo (a main build, or one made before CI wrote it)
 * writes a note without one: [appRepos] (AppHub id to `owner/name`, from `apps.json`) says which app it is, and the note then carries that repo.
 */
class ProviderNotesRepository(
    private val store: NotesStore,
    private val appRepos: suspend () -> Map<String, String> = { emptyMap() },
) : NotesRepository {

    private var knownRepos: Map<String, String> = emptyMap()

    override fun notes(repo: String, prNumber: Int?): Flow<List<FeedbackNote>> =
        notesOfApp(repo).map { notes -> notes.filter { it.prNumber == prNumber } }

    override fun notesOfApp(repo: String): Flow<List<FeedbackNote>> =
        store.changes
            .onStart { emit(Unit) }
            .map { load(repo).sortedByDescending { it.createdAt } }

    override suspend fun updateText(repo: String, prNumber: Int?, noteId: String, text: String) =
        store.updateText(repo, prNumber, noteId, text)

    override suspend fun delete(repo: String, prNumber: Int?, noteId: String) = store.delete(repo, prNumber, noteId)

    /** Only a note that is still open is marked sent. */
    override suspend fun markSent(repo: String, prNumber: Int?, noteIds: List<String>) {
        val open = load(repo).filter { it.prNumber == prNumber && it.id in noteIds && it.status == FeedbackStatus.Open }
        open.forEach { store.setStatus(repo, prNumber, it.id, FeedbackStatus.Sent) }
    }

    override suspend fun setBranch(repo: String, prNumber: Int?, noteIds: List<String>, branch: String) {
        load(repo).filter { it.prNumber == prNumber && it.id in noteIds }.forEach { store.setBranch(repo, prNumber, it.id, branch) }
    }

    override suspend fun markDone(repo: String, prNumber: Int?, noteIds: List<String>) {
        val sent = load(repo).filter { it.prNumber == prNumber && it.id in noteIds && it.status == FeedbackStatus.Sent }
        sent.forEach { store.setStatus(repo, prNumber, it.id, FeedbackStatus.Done) }
    }

    override suspend fun readImage(repo: String, prNumber: Int?, noteId: String, fileName: String): ByteArray? =
        store.readImage(repo, prNumber, noteId, fileName)

    /** The notes of the app with this [repo], those written without a repo by one of its ids included (they get the repo). */
    private suspend fun load(repo: String): List<FeedbackNote> {
        val ids = idsOf(repo)
        return store.notesOfApp(repo, ids).map { if (it.repo.isBlank()) it.copy(repo = repo) else it }
    }

    /** The AppHub ids of the app with this repo, asked again while nothing is known (a failed or empty first answer is no answer). */
    private suspend fun idsOf(repo: String): Set<String> {
        if (knownRepos.isEmpty()) knownRepos = try { appRepos() } catch (e: kotlin.coroutines.cancellation.CancellationException) { throw e } catch (_: Exception) { emptyMap() }
        return knownRepos.filterValues { it.equals(repo, ignoreCase = true) }.keys
    }

    companion object {
        /** The repository over the provider, finding the repo of a note without one from `apps.json` through [github]. */
        fun create(store: NotesStore, github: GithubApi): ProviderNotesRepository = ProviderNotesRepository(store) { github.appRepos() }
    }
}
