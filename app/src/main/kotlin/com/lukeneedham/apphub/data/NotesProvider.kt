package com.lukeneedham.apphub.data

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.lukeneedham.apphub.domain.NoteColumns
import com.lukeneedham.apphub.domain.NoteFiles
import com.lukeneedham.apphub.domain.NotesCaller
import com.lukeneedham.apphub.domain.NotesFilter
import com.lukeneedham.apphub.domain.NotesContract
import com.lukeneedham.apphub.domain.WishlistRequestKicker
import java.io.File
import java.io.FileNotFoundException

/**
 * The notes of the debug builds installed by AppHub (docs/feedback-notes.md of ci-workflows), and the wishlist requests of the apps (docs/wishlist.md). Exported with no permission, and every call
 * is checked by [NotesCallerGate]: the installer is the gate, and an app only reaches its own repo's notes. A signature permission cannot work, as every app has a debug keystore of its own.
 * The wishlist route is only for apps that AppHub installed too, but an app may ask for an item in the wishlist of any app: that is what it is for.
 */
class NotesProvider : ContentProvider() {
    private lateinit var database: NotesDatabase
    private lateinit var gate: NotesCallerGate
    private lateinit var files: NoteFiles
    private lateinit var wishlist: WishlistRequestEndpoint

    override fun onCreate(): Boolean {
        val context = context ?: return false
        database = NotesDatabase.of(context)
        gate = NotesCallerGate(context)
        files = NoteFiles(File(context.filesDir, "notes"))
        wishlist = WishlistRequestEndpoint(database, files)
        return true
    }

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor? {
        val caller = gate.identify()
        if (matcher.match(uri) == wishlistCode) return wishlist.query(projection, selection, selectionArgs)
        requireNotes(uri)
        val (where, args) = where(caller, uri, selection, selectionArgs)
        val cursor = database.readableDatabase.query("notes", projection, where, args, null, null, sortOrder ?: "${NoteColumns.createdAt} DESC")
        cursor.setNotificationUri(requireNotNull(context).contentResolver, NotesUris.notes)
        return cursor
    }

    /** The images of the note are already written (the app writes them first). A note with the same repo, PR and id is kept as it is. */
    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        val caller = gate.identify()
        if (matcher.match(uri) == wishlistCode) return insertWishlistRequest(values)
        requireNotes(uri)
        val row = only(values, NoteColumns.all)
        val id = row.getAsString(NoteColumns.id)
        require(id != null && files.isValidNoteId(id)) { "Bad note id" }
        // The repo is the caller's own, never what the app says (older builds still send one)
        when (caller) {
            is NotesCaller.App -> row.put(NoteColumns.repo, caller.repo)
            NotesCaller.AppHub -> if (row.getAsString(NoteColumns.repo) == null) row.put(NoteColumns.repo, "")
        }
        if (!row.containsKey(NoteColumns.status)) row.put(NoteColumns.status, "open")
        database.writableDatabase.insertWithOnConflict("notes", null, row, android.database.sqlite.SQLiteDatabase.CONFLICT_IGNORE)
        notifyChange()
        return NotesUris.notes.buildUpon()
            .appendQueryParameter(NoteColumns.id, id)
            .build()
    }

    /** A wishlist request of an app (`docs/wishlist.md#adding-an-item-from-an-app` of ci-workflows): stored, then AppHub starts on it. */
    private fun insertWishlistRequest(values: ContentValues?): Uri {
        val uri = wishlist.insert(values)
        (context?.applicationContext as? WishlistRequestKicker)?.kick()
        return uri
    }

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int {
        val caller = gate.identify()
        requireNotes(uri)
        // The key of a note never changes
        val row = only(values, NoteColumns.all - setOf(NoteColumns.id, NoteColumns.repo, NoteColumns.prNumber))
        if (row.size() == 0) return 0
        val (where, args) = where(caller, uri, selection, selectionArgs)
        val count = database.writableDatabase.update("notes", row, where, args)
        if (count > 0) notifyChange()
        return count
    }

    /** Removes the rows and the images of the notes. */
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int {
        val caller = gate.identify()
        requireNotes(uri)
        val (where, args) = where(caller, uri, selection, selectionArgs)
        val db = database.writableDatabase
        val ids = db.query("notes", arrayOf(NoteColumns.id), where, args, null, null, null).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }
        }
        val count = db.delete("notes", where, args)
        ids.forEach { files.deleteNote(it) }
        if (count > 0) notifyChange()
        return count
    }

    /** `files/<noteId>/<fileName>`, mode `r` or `w`. */
    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        val caller = gate.identify()
        if (matcher.match(uri) != filesCode) throw FileNotFoundException("Not a file: $uri")
        val segments = uri.pathSegments
        val file = if (segments.size >= 3) files.file(segments[1], segments[2]) else null
        if (file == null) throw FileNotFoundException("Bad file: $uri")
        // An app may only open the images of its own notes. Its images are written before the note row, so a note that is not there yet is fine
        if (caller is NotesCaller.App) {
            val owner = repoOfNote(segments[1])
            if (owner != null && owner != caller.repo) throw FileNotFoundException("Not a file of this app: $uri")
        }
        val flags = when (mode) {
            "r" -> ParcelFileDescriptor.MODE_READ_ONLY
            "w", "wt" -> {
                file.parentFile?.mkdirs()
                ParcelFileDescriptor.MODE_WRITE_ONLY or ParcelFileDescriptor.MODE_CREATE or ParcelFileDescriptor.MODE_TRUNCATE
            }
            else -> throw FileNotFoundException("Mode $mode is not allowed")
        }
        return ParcelFileDescriptor.open(file, flags)
    }

    override fun getType(uri: Uri): String? = when (matcher.match(uri)) {
        notesCode -> "vnd.android.cursor.dir/vnd.${NotesContract.authority}.note"
        filesCode -> "image/png"
        wishlistCode -> "vnd.android.cursor.dir/vnd.${NotesContract.authority}.wishlist"
        else -> null
    }

    /** Only the known columns of what an app sent. */
    private fun only(values: ContentValues?, columns: List<String>): ContentValues {
        val row = ContentValues()
        val sent = requireNotNull(values)
        columns.filter { sent.containsKey(it) }.forEach { column ->
            when (val value = sent.get(column)) {
                null -> row.putNull(column)
                is Number -> row.put(column, value.toLong())
                else -> row.put(column, value.toString())
            }
        }
        return row
    }

    private fun requireNotes(uri: Uri) = require(matcher.match(uri) == notesCode) { "Unknown URI: $uri" }

    /** What the URI and the caller's selection ask for, narrowed to the caller's own repo when it is an app (see [NotesFilter]). */
    private fun where(caller: NotesCaller, uri: Uri, selection: String?, selectionArgs: Array<String>?) =
        NotesFilter.where(
            callerRepo = (caller as? NotesCaller.App)?.repo,
            repoParameter = uri.getQueryParameter(NotesContract.repoParameter),
            prParameter = uri.getQueryParameter(NotesContract.prParameter),
            selection = selection,
            selectionArgs = selectionArgs,
        )

    /** The repo of the note with this id, or null when there is no such note (yet). */
    private fun repoOfNote(noteId: String): String? =
        database.readableDatabase.query("notes", arrayOf(NoteColumns.repo), "${NoteColumns.id} = ?", arrayOf(noteId), null, null, null).use {
            if (it.moveToFirst()) it.getString(0) else null
        }

    private fun notifyChange() = requireNotNull(context).contentResolver.notifyChange(NotesUris.notes, null)

    private companion object {
        const val notesCode = 1
        const val filesCode = 2
        const val wishlistCode = 3
        val matcher = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(NotesContract.authority, "notes", notesCode)
            addURI(NotesContract.authority, "files/*/*", filesCode)
            addURI(NotesContract.authority, "wishlist", wishlistCode)
        }
    }
}
