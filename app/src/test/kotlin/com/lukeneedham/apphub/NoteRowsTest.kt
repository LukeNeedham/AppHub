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
    private val note = FeedbackNote("n1", "bar", "o/r", 7, "claude/x", "1.0", "Home", "It \"breaks\"", listOf(component), 99L, FeedbackStatus.Sent, "20261224-153000")

    @Test
    fun aNoteSurvivesItsRow() = assertEquals(note, NoteRows.fromRow(NoteRows.toRow(note)))

    @Test
    fun theMainBuildKeepsANullPr() {
        val main = note.copy(prNumber = null, branch = null, roundId = null, components = emptyList())
        assertEquals(main, NoteRows.fromRow(NoteRows.toRow(main)))
    }

    @Test
    fun aStatusThatIsNotKnownIsOpen() = assertEquals(FeedbackStatus.Open, NoteRows.statusOf("archived"))

    @Test
    fun brokenComponentsGiveNone() = assertEquals(emptyList<FeedbackComponent>(), NoteRows.componentsFromJson("{not json"))

    @Test
    fun aRowWithoutAnIdIsDropped() = assertNull(NoteRows.fromRow(mapOf(NoteColumns.repo to "o/r")))
}
