package com.lukeneedham.apphub

import com.lukeneedham.apphub.data.FakeNotesRepository
import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.domain.FeedbackStatus
import com.lukeneedham.apphub.ui.FeedbackNotesModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FeedbackNotesModelTest {

    private val repo = "Owner/App"

    private fun note(id: String, status: FeedbackStatus = FeedbackStatus.Open, pr: Int? = 7, createdAt: Long = 1) = FeedbackNote(
        id = id, appId = "app", repo = repo, prNumber = pr, branch = "b", build = "1", route = "Home", text = "text $id",
        components = emptyList(), createdAt = createdAt, status = status, roundId = null,
    )

    private fun TestScope.model(notes: List<FeedbackNote>, pr: Int? = 7, wholeApp: Boolean = false, images: Map<String, ByteArray> = emptyMap()): Pair<FeedbackNotesModel, FakeNotesRepository> {
        val repository = FakeNotesRepository(notes, images)
        return FeedbackNotesModel(backgroundScope, repo, pr, wholeApp, repository) to repository
    }

    @Test
    fun `open notes are ticked by default, newest first`() = runTest(UnconfinedTestDispatcher()) {
        val (model, _) = model(listOf(note("n1", createdAt = 1), note("n2", createdAt = 2)))
        assertEquals(listOf("n2", "n1"), model.state.value.items.map { it.note.id })
        assertEquals(listOf("n2", "n1"), model.state.value.selectedNotes.map { it.id })
    }

    @Test
    fun `unticking and ticking a note changes the selection`() = runTest(UnconfinedTestDispatcher()) {
        val (model, _) = model(listOf(note("n1"), note("n2")))
        model.setSelected(FeedbackNotesModel.keyOf(note("n1")), false)
        assertEquals(listOf("n2"), model.state.value.selectedNotes.map { it.id })
        model.setSelected(FeedbackNotesModel.keyOf(note("n1")), true)
        assertEquals(2, model.state.value.selectedNotes.size)
    }

    @Test
    fun `only open notes are selectable`() = runTest(UnconfinedTestDispatcher()) {
        val (model, _) = model(listOf(note("n1"), note("n2", FeedbackStatus.Sent), note("n3", FeedbackStatus.Done)))
        // Ticking a note that is not open does nothing
        model.setSelected(FeedbackNotesModel.keyOf(note("n2")), true)
        assertEquals(listOf("n1"), model.state.value.selectedNotes.map { it.id })
        assertEquals(listOf(true, false, false), model.state.value.items.sortedBy { it.note.id }.map { it.selectable })
    }

    @Test
    fun `a note that is sent leaves the selection`() = runTest(UnconfinedTestDispatcher()) {
        val (model, repository) = model(listOf(note("n1"), note("n2")))
        repository.markSent(repo, 7, listOf("n1"), "20261224-153000")
        assertEquals(listOf("n2"), model.state.value.selectedNotes.map { it.id })
    }

    @Test
    fun `editing a note changes its text`() = runTest(UnconfinedTestDispatcher()) {
        val (model, _) = model(listOf(note("n1")))
        model.editText(FeedbackNotesModel.keyOf(note("n1")), "new text")
        assertEquals("new text", model.state.value.items.single().note.text)
    }

    @Test
    fun `deleting a note removes it`() = runTest(UnconfinedTestDispatcher()) {
        val (model, _) = model(listOf(note("n1")))
        val key = FeedbackNotesModel.keyOf(note("n1"))
        model.setSelected(key, false)
        model.delete(key)
        assertTrue(model.state.value.items.isEmpty())
    }

    @Test
    fun `the notes of other PRs are not listed, except for the whole app`() = runTest(UnconfinedTestDispatcher()) {
        val notes = listOf(note("n1", pr = 7), note("n1", pr = 8), note("n1", pr = null))
        assertEquals(1, model(notes, pr = 7).first.state.value.items.size)
        assertEquals(1, model(notes, pr = null).first.state.value.items.size)
        val (all, _) = model(notes, pr = null, wholeApp = true)
        assertEquals(3, all.state.value.items.size)
        // The same id in three PRs is three keys: unticking one leaves the others
        all.setSelected(FeedbackNotesModel.keyOf(note("n1", pr = 8)), false)
        assertEquals(setOf(7, null), all.state.value.selectedNotes.map { it.prNumber }.toSet())
    }

    @Test
    fun `an image is read from the repository`() = runTest(UnconfinedTestDispatcher()) {
        val bytes = byteArrayOf(1, 2, 3)
        val (model, _) = model(listOf(note("n1")), images = mapOf(FakeNotesRepository.imageKey(repo, 7, "n1", "n1-c1.png") to bytes))
        assertTrue(bytes.contentEquals(model.readImage(note("n1"), "n1-c1.png")))
        assertNull(model.readImage(note("n1"), "missing.png"))
        assertFalse(model.state.value.items.isEmpty())
    }
}
