package com.lukeneedham.apphub.data

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.lukeneedham.apphub.domain.NoteFiles
import com.lukeneedham.apphub.domain.NotesContract
import com.lukeneedham.apphub.domain.RepoNames
import com.lukeneedham.apphub.domain.WishlistRequestColumns
import com.lukeneedham.apphub.domain.WishlistRequestStatus

/**
 * The wishlist route of the provider, `content://com.lukeneedham.apphub.notes/wishlist`: an app inserts a request and reads its outcome by id.
 * The caller has passed the gate already. An app may only send the fields of [WishlistRequestColumns.fromApps]; the status, the file name and the error are AppHub's.
 */
class WishlistRequestEndpoint(private val database: NotesDatabase, private val files: NoteFiles) {

    /** Stores the request as pending and returns its URI. A request with the id of an earlier one is kept as it was, so a retry is harmless. */
    fun insert(values: ContentValues?): Uri {
        val sent = requireNotNull(values) { "No values" }
        val id = sent.getAsString(WishlistRequestColumns.id)
        val repo = sent.getAsString(WishlistRequestColumns.repo)
        val title = sent.getAsString(WishlistRequestColumns.title)?.trim()
        val text = sent.getAsString(WishlistRequestColumns.text).orEmpty()
        require(id != null && files.isValidNoteId(id)) { "Bad request id" }
        require(repo != null && RepoNames.isValid(repo)) { "Bad repo" }
        require(!title.isNullOrEmpty() && title.length <= WishlistRequestColumns.maxTitleLength) { "Bad title" }
        require(text.length <= WishlistRequestColumns.maxTextLength) { "The text is too long" }
        val row = ContentValues().apply {
            put(WishlistRequestColumns.id, id)
            put(WishlistRequestColumns.repo, repo)
            put(WishlistRequestColumns.title, title)
            put(WishlistRequestColumns.text, text)
            put(WishlistRequestColumns.createdAt, sent.getAsLong(WishlistRequestColumns.createdAt) ?: System.currentTimeMillis())
            put(WishlistRequestColumns.status, WishlistRequestStatus.Pending.column)
        }
        database.writableDatabase.insertWithOnConflict(WishlistRequestTable.name, null, row, SQLiteDatabase.CONFLICT_IGNORE)
        return WishlistUris.requests.buildUpon().appendQueryParameter(WishlistRequestColumns.id, id).build()
    }

    /** Only by id: `selection` is `id = ?` and the one argument is the id, so an app reads its own request and nothing is a free SQL. */
    fun query(projection: Array<String>?, selection: String?, selectionArgs: Array<String>?): Cursor {
        require(selection == "${WishlistRequestColumns.id} = ?" && selectionArgs?.size == 1) { "Query a request by its id: id = ?" }
        val columns = (projection ?: WishlistRequestColumns.all.toTypedArray()).filter { it in WishlistRequestColumns.all }.toTypedArray()
        return database.readableDatabase.query(WishlistRequestTable.name, columns, selection, selectionArgs, null, null, null)
    }
}

/** The URIs of the wishlist route. */
object WishlistUris {
    val requests: Uri = Uri.parse("content://${NotesContract.authority}/wishlist")
}
