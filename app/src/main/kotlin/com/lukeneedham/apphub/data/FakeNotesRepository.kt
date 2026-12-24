package com.lukeneedham.apphub.data

import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.domain.FeedbackStatus
import com.lukeneedham.apphub.domain.NotesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * An in-memory [NotesRepository], for tests and until the provider-backed one (the storage stream) is bound in Koin. [images] holds the PNGs by
 * `repo|pr|noteId|fileName` (see [imageKey]); a missing one reads as null.
 */
class FakeNotesRepository(
    initial: List<FeedbackNote> = emptyList(),
    private val images: Map<String, ByteArray> = emptyMap(),
) : NotesRepository {

    private val all = MutableStateFlow(initial)

    override fun notes(repo: String, prNumber: Int?): Flow<List<FeedbackNote>> =
        all.map { list -> list.filter { it.repo == repo && it.prNumber == prNumber }.sortedByDescending { it.createdAt } }

    override fun notesOfApp(repo: String): Flow<List<FeedbackNote>> =
        all.map { list -> list.filter { it.repo == repo }.sortedByDescending { it.createdAt } }

    override suspend fun updateText(repo: String, prNumber: Int?, noteId: String, text: String) =
        change(repo, prNumber, setOf(noteId)) { it.copy(text = text) }

    override suspend fun delete(repo: String, prNumber: Int?, noteId: String) {
        all.value = all.value.filterNot { it.repo == repo && it.prNumber == prNumber && it.id == noteId }
    }

    override suspend fun markSent(repo: String, prNumber: Int?, noteIds: List<String>) =
        change(repo, prNumber, noteIds.toSet()) { it.copy(status = FeedbackStatus.Sent) }

    override suspend fun setBranch(repo: String, prNumber: Int?, noteIds: List<String>, branch: String) =
        change(repo, prNumber, noteIds.toSet()) { it.copy(branch = branch) }

    override suspend fun markDone(repo: String, prNumber: Int?, noteIds: List<String>) =
        change(repo, prNumber, noteIds.toSet()) { it.copy(status = FeedbackStatus.Done) }

    override suspend fun readImage(repo: String, prNumber: Int?, noteId: String, fileName: String): ByteArray? =
        images[imageKey(repo, prNumber, noteId, fileName)]

    private fun change(repo: String, prNumber: Int?, ids: Set<String>, transform: (FeedbackNote) -> FeedbackNote) {
        all.value = all.value.map { if (it.repo == repo && it.prNumber == prNumber && it.id in ids) transform(it) else it }
    }

    companion object {
        fun imageKey(repo: String, prNumber: Int?, noteId: String, fileName: String) = "$repo|${prNumber ?: "main"}|$noteId|$fileName"
    }
}
