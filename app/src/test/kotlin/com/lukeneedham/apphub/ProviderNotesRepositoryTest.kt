package com.lukeneedham.apphub

import com.lukeneedham.apphub.data.ProviderNotesRepository
import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.domain.FeedbackStatus
import com.lukeneedham.apphub.domain.NotesStore
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ProviderNotesRepositoryTest {
    private class FakeStore(var notes: List<FeedbackNote>) : NotesStore {
        override val changes = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
        val deleted = mutableListOf<String>()

        override suspend fun notesOfApp(repo: String, appIds: Set<String>) = notes.filter { it.repo == repo || (it.repo.isBlank() && it.appId in appIds) }

        override suspend fun updateText(repo: String, prNumber: Int?, noteId: String, text: String) = change(repo, prNumber, noteId) { it.copy(text = text) }

        override suspend fun setStatus(repo: String, prNumber: Int?, noteId: String, status: FeedbackStatus) =
            change(repo, prNumber, noteId) { it.copy(status = status) }

        override suspend fun setBranch(repo: String, prNumber: Int?, noteId: String, branch: String) =
            change(repo, prNumber, noteId) { it.copy(branch = branch) }

        override suspend fun delete(repo: String, prNumber: Int?, noteId: String) {
            notes = notes.filterNot { it.matches(repo, prNumber, noteId) }
            deleted += noteId
            changes.tryEmit(Unit)
        }

        override suspend fun readImage(repo: String, prNumber: Int?, noteId: String, fileName: String): ByteArray? =
            if (fileName == "a.png") byteArrayOf(1) else null

        private fun change(repo: String, prNumber: Int?, noteId: String, edit: (FeedbackNote) -> FeedbackNote) {
            notes = notes.map { if (it.matches(repo, prNumber, noteId)) edit(it) else it }
            changes.tryEmit(Unit)
        }

        private fun FeedbackNote.matches(repo: String, prNumber: Int?, noteId: String) = this.repo == repo && this.prNumber == prNumber && id == noteId
    }

    private fun note(id: String, pr: Int?, at: Long, status: FeedbackStatus = FeedbackStatus.Open) =
        FeedbackNote(id, "bar", "o/r", pr, null, "1", "Home", "t", emptyList(), at, status)

    @Test
    fun notesOfAPrAreNewestFirstAndOnlyThatPr() = runTest {
        val store = FakeStore(listOf(note("n1", 1, 10), note("n2", 1, 30), note("n3", 2, 20), note("n4", null, 40)))
        val repository = ProviderNotesRepository(store)
        assertEquals(listOf("n2", "n1"), repository.notes("o/r", 1).first().map { it.id })
        assertEquals(listOf("n4"), repository.notes("o/r", null).first().map { it.id })
        assertEquals(listOf("n4", "n2", "n3", "n1"), repository.notesOfApp("o/r").first().map { it.id })
    }

    @Test
    fun aNoteWrittenWithoutARepoIsFoundByItsAppId() = runTest {
        val noRepo = FeedbackNote("n1", "bar", "", null, null, "1", "Home", "t", emptyList(), 10, FeedbackStatus.Open)
        val other = FeedbackNote("n2", "foo", "", null, null, "1", "Home", "t", emptyList(), 20, FeedbackStatus.Open)
        val repository = ProviderNotesRepository(FakeStore(listOf(noRepo, other))) { mapOf("bar" to "O/R", "foo" to "o/other") }
        val found = repository.notes("o/r", null).first()
        assertEquals(listOf("n1"), found.map { it.id })
        assertEquals("o/r", found.single().repo)
    }

    @Test
    fun theFlowUpdatesWhenTheStoreChanges() = runTest(UnconfinedTestDispatcher()) {
        val store = FakeStore(listOf(note("n1", 1, 10)))
        val repository = ProviderNotesRepository(store)
        val seen = mutableListOf<List<String>>()
        val collector = launch { repository.notes("o/r", 1).collect { seen += it.map { n -> n.text } } }
        repository.updateText("o/r", 1, "n1", "new")
        collector.cancel()
        assertEquals(listOf(listOf("t"), listOf("new")), seen)
    }

    @Test
    fun onlyOpenNotesAreMarkedSent() = runTest {
        val store = FakeStore(listOf(note("n1", 1, 1), note("n2", 1, 2, FeedbackStatus.Done), note("n3", 1, 3), note("n4", 2, 4)))
        ProviderNotesRepository(store).markSent("o/r", 1, listOf("n1", "n2", "n4"))
        assertEquals(
            listOf(FeedbackStatus.Sent, FeedbackStatus.Done, FeedbackStatus.Open, FeedbackStatus.Open),
            store.notes.map { it.status },
        )
    }

    @Test
    fun markDoneOnlyFinishesTheSentNotesGiven() = runTest {
        val store = FakeStore(
            listOf(
                note("n1", 1, 1, FeedbackStatus.Sent),
                note("n2", 1, 2, FeedbackStatus.Sent),
                note("n3", 2, 3, FeedbackStatus.Sent),
                note("n4", 1, 4),
            ),
        )
        ProviderNotesRepository(store).markDone("o/r", 1, listOf("n1", "n3", "n4"))
        assertEquals(
            listOf(FeedbackStatus.Done, FeedbackStatus.Sent, FeedbackStatus.Sent, FeedbackStatus.Open),
            store.notes.map { it.status },
        )
    }

    @Test
    fun deleteAndReadImageGoToTheStore() = runTest {
        val store = FakeStore(listOf(note("n1", 1, 1)))
        val repository = ProviderNotesRepository(store)
        assertEquals(1, repository.readImage("o/r", 1, "n1", "a.png")!!.size)
        assertEquals(null, repository.readImage("o/r", 1, "n1", "b.png"))
        repository.delete("o/r", 1, "n1")
        assertEquals(listOf("n1"), store.deleted)
    }
}
