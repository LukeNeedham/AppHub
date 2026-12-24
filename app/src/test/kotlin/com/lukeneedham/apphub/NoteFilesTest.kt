package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.NoteFiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class NoteFilesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun files() = NoteFiles(folder.root)

    @Test
    fun filesAreKeptUnderRepoPrAndNote() {
        val file = files().file("owner/name", "12", "n1", "c1.png")
        assertEquals(java.io.File(folder.root, "owner/name/12/n1/c1.png"), file)
        assertEquals(java.io.File(folder.root, "owner/name/main/n2"), files().directory("owner/name", "main", "n2"))
    }

    @Test
    fun uuidNotesAndPlainImageNamesAreAccepted() {
        val id = "3f2b8c1e-9d4a-4e6b-8a1f-0c5d7e9b2a64"
        assertEquals(java.io.File(folder.root, "o/r/main/$id/c2-screen.png"), files().file("o/r", "main", id, "c2-screen.png"))
        assertTrue(files().isValidNoteId(id))
    }

    @Test
    fun namesThatLeaveTheDirectoryAreRefused() {
        assertNull(files().file("owner/name", "12", "n1", "../x.png"))
        assertNull(files().file("owner/name", "12", "n1", "a/b.png"))
        assertNull(files().file("owner/name", "12", "..", "x.png"))
        assertNull(files().file("../name", "12", "n1", "x.png"))
        assertNull(files().file("owner/..", "12", "n1", "x.png"))
        assertNull(files().file("owner/name", "../1", "n1", "x.png"))
        assertNull(files().file("owner", "12", "n1", "x.png"))
        assertNull(files().file("owner/name", "12", "n1", ".hidden"))
    }

    @Test
    fun deletingANoteRemovesItsImagesOnly() {
        val files = files()
        val one = files.file("o/r", "main", "n1", "a.png")!!.also { it.parentFile!!.mkdirs(); it.writeText("x") }
        val two = files.file("o/r", "main", "n2", "a.png")!!.also { it.parentFile!!.mkdirs(); it.writeText("x") }
        files.deleteNote("o/r", "main", "n1")
        assertFalse(one.exists())
        assertTrue(two.exists())
    }
}
