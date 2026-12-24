package com.lukeneedham.apphub.data

import android.net.Uri
import com.lukeneedham.apphub.domain.NotesContract

/** The URIs of the notes provider. */
object NotesUris {
    val notes: Uri = Uri.parse("content://${NotesContract.authority}/notes")

    /** The notes of an app, or of one PR of it (prNumber null = the main build). */
    fun notes(repo: String, prNumber: Int?, withPr: Boolean): Uri {
        val builder = notes.buildUpon().appendQueryParameter(NotesContract.repoParameter, repo)
        if (withPr) builder.appendQueryParameter(NotesContract.prParameter, NotesContract.prKey(prNumber))
        return builder.build()
    }

    /** The image of a note: the note id is a UUID, so nothing else is needed. */
    fun file(noteId: String, fileName: String): Uri =
        Uri.parse("content://${NotesContract.authority}/files").buildUpon()
            .appendPath(noteId)
            .appendPath(fileName)
            .build()
}
