package com.lukeneedham.apphub.data

import android.content.ContentResolver
import android.content.Context
import android.content.ContentValues
import android.database.ContentObserver
import android.database.Cursor
import android.os.Handler
import android.os.Looper
import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.domain.FeedbackStatus
import com.lukeneedham.apphub.domain.NoteColumns
import com.lukeneedham.apphub.domain.NoteRows
import com.lukeneedham.apphub.domain.NotesStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException

/** [NotesStore] over the content resolver: the same path the apps use, so AppHub is held to the same rules. */
class AndroidNotesStore(context: Context) : NotesStore {

    private val resolver: ContentResolver = context.contentResolver

    override val changes: Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        resolver.registerContentObserver(NotesUris.notes, true, observer)
        awaitClose { resolver.unregisterContentObserver(observer) }
    }

    override suspend fun notesOfApp(repo: String, appIds: Set<String>): List<FeedbackNote> = withContext(Dispatchers.IO) {
        val ids = appIds.toList()
        val byApp = if (ids.isEmpty()) "" else " OR ${NoteColumns.appId} IN (${ids.joinToString(",") { "?" }})"
        val cursor = resolver.query(NotesUris.notes, null, "${NoteColumns.repo} = ?$byApp", (listOf(repo) + ids).toTypedArray(), null)
            ?: return@withContext emptyList()
        cursor.use { readNotes(it) }
    }

    override suspend fun updateText(repo: String, prNumber: Int?, noteId: String, text: String) =
        update(repo, prNumber, noteId, ContentValues().apply { put(NoteColumns.text, text) })

    override suspend fun setStatus(repo: String, prNumber: Int?, noteId: String, status: FeedbackStatus) =
        update(
            repo,
            prNumber,
            noteId,
            ContentValues().apply {
                put(NoteColumns.status, NoteRows.statusName(status))
            },
        )

    override suspend fun setBranch(repo: String, prNumber: Int?, noteId: String, branch: String) =
        update(repo, prNumber, noteId, ContentValues().apply { put(NoteColumns.branch, branch) })

    override suspend fun delete(repo: String, prNumber: Int?, noteId: String) {
        withContext(Dispatchers.IO) {
            resolver.delete(NotesUris.notes, "${NoteColumns.id} = ?", arrayOf(noteId))
        }
    }

    override suspend fun readImage(repo: String, prNumber: Int?, noteId: String, fileName: String): ByteArray? = withContext(Dispatchers.IO) {
        try {
            resolver.openInputStream(NotesUris.file(noteId, fileName))?.use { it.readBytes() }
        } catch (e: FileNotFoundException) {
            null
        }
    }

    private suspend fun update(repo: String, prNumber: Int?, noteId: String, values: ContentValues) {
        withContext(Dispatchers.IO) {
            resolver.update(NotesUris.notes, values, "${NoteColumns.id} = ?", arrayOf(noteId))
        }
    }

    private fun readNotes(cursor: Cursor): List<FeedbackNote> = buildList {
        while (cursor.moveToNext()) {
            val row = cursor.columnNames.associateWith { name ->
                val index = cursor.getColumnIndexOrThrow(name)
                when {
                    cursor.isNull(index) -> null
                    name == NoteColumns.prNumber -> cursor.getInt(index)
                    name == NoteColumns.createdAt -> cursor.getLong(index)
                    else -> cursor.getString(index)
                }
            }
            NoteRows.fromRow(row)?.let(::add)
        }
    }
}
