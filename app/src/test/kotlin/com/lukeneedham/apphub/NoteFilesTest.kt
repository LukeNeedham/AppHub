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
    fun filesAreKeptUnderTheNoteId() {
        assertEquals(java.io.File(folder.root, "n1/c1.png"), files().file("n1", "c1.png"))
        assertEquals(java.io.File(folder.root, "n2"), files().directory("n2"))
    }

    @Test
    fun uuidNotesAndPlainImageNamesAreAccepted() {
        val id = "3f2b8c1e-9d4a-4e6b-8a1f-0c5d7e9b2a64"
        assertEquals(java.io.File(folder.root, "$id/c2-screen.png"), files().file(id, "c2-screen.png"))
        assertTrue(files().isValidNoteId(id))
    }

    @Test
    fun namesThatLeaveTheDirectoryAreRefused() {
        assertNull(files().file("n1", "../x.png"))
        assertNull(files().file("n1", "a/b.png"))
        assertNull(files().file("..", "x.png"))
        assertNull(files().file("a/b", "x.png"))
        assertNull(files().file("n1", ".hidden"))
        assertFalse(files().isValidNoteId(""))
    }

    @Test
    fun deletingANoteRemovesItsImagesOnly() {
        val files = files()
        val one = files.file("n1", "a.png")!!.also { it.parentFile!!.mkdirs(); it.writeText("x") }
        val two = files.file("n2", "a.png")!!.also { it.parentFile!!.mkdirs(); it.writeText("x") }
        files.deleteNote("n1")
        assertFalse(one.exists())
        assertTrue(two.exists())
    }
}
