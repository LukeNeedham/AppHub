package com.lukeneedham.apphub.domain

import java.io.File

/**
 * Where the images of the notes are kept: `<root>/<repo>/<pr or main>/<noteId>/<fileName>`. Every part comes from another app, so each is checked
 * and a name that could leave the directory (`..`, a slash) gives null.
 */
class NoteFiles(private val root: File) {
    fun directory(repo: String, prKey: String, noteId: String): File? {
        val owner = repo.substringBefore('/', "")
        val name = repo.substringAfter('/', "")
        if (!isSafeName(owner) || !isSafeName(name) || !isSafePr(prKey) || !isSafeName(noteId)) return null
        return File(root, "$owner/$name/$prKey/$noteId")
    }

    fun file(repo: String, prKey: String, noteId: String, fileName: String): File? {
        if (!isSafeName(fileName)) return null
        return directory(repo, prKey, noteId)?.let { File(it, fileName) }
    }

    /** Removes the images of a note. */
    fun deleteNote(repo: String, prKey: String, noteId: String) {
        directory(repo, prKey, noteId)?.deleteRecursively()
    }

    fun isValidRepo(repo: String): Boolean = directory(repo, NotesContract.mainPr, "n1") != null

    fun isValidNoteId(noteId: String): Boolean = isSafeName(noteId)

    private fun isSafePr(key: String) = key == NotesContract.mainPr || (key.isNotEmpty() && key.all { it.isDigit() })

    private fun isSafeName(name: String) = name.isNotEmpty() && !name.startsWith(".") && name.all { it.isLetterOrDigit() || it in "._-" }
}
