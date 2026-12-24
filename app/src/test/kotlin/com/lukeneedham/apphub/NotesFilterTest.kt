package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.NotesFilter
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotesFilterTest {
    @Test
    fun anAppIsAlwaysNarrowedToItsOwnRepoWhateverTheUriNames() {
        val (where, args) = NotesFilter.where("o/mine", "o/other", null, null, null)
        assertEquals("repo = ?", where)
        assertArrayEquals(arrayOf("o/mine"), args)
    }

    @Test
    fun anAppsOwnSelectionCannotWidenItBeyondItsRepo() {
        // The selection is in brackets, so an OR in it stays inside them
        val (where, args) = NotesFilter.where("o/mine", null, null, "id = ? OR 1 = 1", arrayOf("x"))
        assertEquals("repo = ? AND (id = ? OR 1 = 1)", where)
        assertArrayEquals(arrayOf("o/mine", "x"), args)
    }

    @Test
    fun appHubMayNameAnyRepoAndPr() {
        val (where, args) = NotesFilter.where(null, "o/any", "12", null, null)
        assertEquals("repo = ? AND prNumber = ?", where)
        assertArrayEquals(arrayOf("o/any", "12"), args)
    }

    @Test
    fun theMainBuildIsThePrWithNoNumber() {
        val (where, args) = NotesFilter.where("o/mine", null, "main", null, null)
        assertEquals("repo = ? AND prNumber IS NULL", where)
        assertArrayEquals(arrayOf("o/mine"), args)
    }

    @Test
    fun appHubWithNothingNamedSeesEverything() {
        val (where, args) = NotesFilter.where(null, null, null, null, null)
        assertNull(where)
        assertNull(args)
    }
}
