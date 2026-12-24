package com.lukeneedham.apphub.domain

import java.io.File

/**
 * Where the images of the notes are kept: `<root>/<noteId>/<fileName>`. A note id is a UUID, unique on its own, so neither the repo nor the PR is in the path
 * (a note can arrive without a repo). Both parts come from another app, so each is checked and a name that could leave the directory
 * (`..`, a slash) gives null.
 */
class NoteFiles(private val root: File) {
    fun directory(noteId: String): File? = if (isSafeName(noteId)) File(root, noteId) else null

    fun file(noteId: String, fileName: String): File? {
        if (!isSafeName(fileName)) return null
        return directory(noteId)?.let { File(it, fileName) }
    }

    /** Removes the images of a note. */
    fun deleteNote(noteId: String) {
        directory(noteId)?.deleteRecursively()
    }

    fun isValidNoteId(noteId: String): Boolean = isSafeName(noteId)

    private fun isSafeName(name: String) = name.isNotEmpty() && !name.startsWith(".") && name.all { it.isLetterOrDigit() || it in "._-" }
}
