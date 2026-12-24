package com.lukeneedham.apphub.data

import android.content.ContentValues
import android.database.Cursor
import com.lukeneedham.apphub.domain.WishlistRequest
import com.lukeneedham.apphub.domain.WishlistRequestColumns
import com.lukeneedham.apphub.domain.WishlistRequestStatus
import com.lukeneedham.apphub.domain.WishlistRequestStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [WishlistRequestStore] in the table of the provider's database. */
class SqlWishlistRequestStore(private val database: NotesDatabase) : WishlistRequestStore {

    override suspend fun pending(): List<WishlistRequest> = withContext(Dispatchers.IO) {
        database.readableDatabase.query(
            WishlistRequestTable.name,
            null,
            "${WishlistRequestColumns.status} = ?",
            arrayOf(WishlistRequestStatus.Pending.column),
            null,
            null,
            "${WishlistRequestColumns.createdAt} ASC",
        ).use { cursor -> buildList { while (cursor.moveToNext()) add(request(cursor)) } }
    }

    override suspend fun setAdded(id: String, fileName: String) = set(id) {
        put(WishlistRequestColumns.status, WishlistRequestStatus.Added.column)
        put(WishlistRequestColumns.fileName, fileName)
        putNull(WishlistRequestColumns.error)
    }

    override suspend fun setFailed(id: String, error: String) = set(id) {
        put(WishlistRequestColumns.status, WishlistRequestStatus.Failed.column)
        put(WishlistRequestColumns.error, error)
    }

    override suspend fun setWaiting(id: String, error: String) = set(id) {
        put(WishlistRequestColumns.error, error)
    }

    private suspend fun set(id: String, values: ContentValues.() -> Unit) = withContext(Dispatchers.IO) {
        database.writableDatabase.update(
            WishlistRequestTable.name,
            ContentValues().apply(values),
            "${WishlistRequestColumns.id} = ?",
            arrayOf(id),
        )
        Unit
    }

    private fun request(cursor: Cursor): WishlistRequest = WishlistRequest(
        id = cursor.string(WishlistRequestColumns.id).orEmpty(),
        repo = cursor.string(WishlistRequestColumns.repo).orEmpty(),
        title = cursor.string(WishlistRequestColumns.title).orEmpty(),
        text = cursor.string(WishlistRequestColumns.text).orEmpty(),
        createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(WishlistRequestColumns.createdAt)),
        status = WishlistRequestStatus.of(cursor.string(WishlistRequestColumns.status)),
        fileName = cursor.string(WishlistRequestColumns.fileName),
        error = cursor.string(WishlistRequestColumns.error),
    )

    private fun Cursor.string(column: String): String? = getColumnIndexOrThrow(column).let { if (isNull(it)) null else getString(it) }
}
