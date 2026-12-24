package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.FeedbackBounds
import com.lukeneedham.apphub.domain.FeedbackComponent
import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.domain.FeedbackStatus
import com.lukeneedham.apphub.domain.NoteColumns
import com.lukeneedham.apphub.domain.NoteRows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoteRowsTest {
    private val component = FeedbackComponent(
        index = 1,
        path = listOf("HomePage", "Button 'Save'"),
        role = "Button",
        text = "Save",
        contentDescription = null,
        siblingIndex = 2,
        bounds = FeedbackBounds(1, 2, 3, 4),
        componentImage = "n1-c1.png",
        screenImage = null,
    )
    private val note = FeedbackNote("n1", "bar", "o/r", 7, "claude/x", "1.0", "Home", "It \"breaks\"", listOf(component), 99L, FeedbackStatus.Sent)

    @Test
    fun aNoteSurvivesItsRow() = assertEquals(note, NoteRows.fromRow(NoteRows.toRow(note)))

    @Test
    fun theDeviceAndTheImageScalesSurviveTheRow() {
        val withDevice = note.copy(
            device = feedbackDevice(),
            components = listOf(component.copy(screenImageScale = 0.53f, componentImageScale = 0.5f)),
        )
        assertEquals(withDevice, NoteRows.fromRow(NoteRows.toRow(withDevice)))
    }

    @Test
    fun theImageTitlesSurviveTheRowAndAnOlderNoteGetsThemFromItsPath() {
        val titled = note.copy(components = listOf(component.copy(componentImageTitle = "Button 'Save'", screenImageTitle = "Full screen with Button 'Save' highlighted")))
        assertEquals(titled, NoteRows.fromRow(NoteRows.toRow(titled)))
        // No stored title (a note of an older build): the same words, made from the path
        assertEquals("Button 'Save'", component.componentTitle)
        assertEquals("Full screen with Button 'Save' highlighted", component.screenTitle)
        assertEquals("Button 'Save'", component.titleOf("n1-c1.png"))
        assertEquals("Full screen with Button 'Save' highlighted", component.copy(screenImage = "c1-screen.png").titleOf("c1-screen.png"))
        assertEquals("Component 3", component.copy(index = 3, path = emptyList()).name)
    }

    @Test
    fun aRowOfAnOlderBuildHasNoDeviceAndFullSizeImages() {
        val row = NoteRows.toRow(note).toMutableMap().apply {
            remove(NoteColumns.device)
            put(NoteColumns.components, "[{\"index\":1,\"path\":[],\"bounds\":{},\"componentImage\":\"c1.png\"}]")
        }
        val read = NoteRows.fromRow(row)!!
        assertNull(read.device)
        assertEquals(1f, read.components.single().screenImageScale)
        assertEquals(1f, read.components.single().componentImageScale)
    }

    @Test
    fun aDeviceThatCannotBeReadIsNoDeviceAndTheNoteStays() {
        val row = NoteRows.toRow(note) + (NoteColumns.device to "{not json")
        assertNull(NoteRows.fromRow(row)!!.device)
        assertEquals(note.id, NoteRows.fromRow(row)!!.id)
    }

    @Test
    fun theMainBuildKeepsANullPr() {
        val main = note.copy(prNumber = null, branch = null, components = emptyList())
        assertEquals(main, NoteRows.fromRow(NoteRows.toRow(main)))
    }

    @Test
    fun aStatusThatIsNotKnownIsOpen() = assertEquals(FeedbackStatus.Open, NoteRows.statusOf("archived"))

    @Test
    fun brokenComponentsGiveNone() = assertEquals(emptyList<FeedbackComponent>(), NoteRows.componentsFromJson("{not json"))

    @Test
    fun aRowWithoutAnIdIsDropped() = assertNull(NoteRows.fromRow(mapOf(NoteColumns.repo to "o/r")))
}
