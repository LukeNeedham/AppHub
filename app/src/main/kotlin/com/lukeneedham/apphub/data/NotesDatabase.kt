package com.lukeneedham.apphub.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.lukeneedham.apphub.domain.NoteColumns
import com.lukeneedham.apphub.domain.WishlistRequestColumns
import com.lukeneedham.apphub.domain.WishlistRequestStatus

/** The notes of every debug build, in one table. A note is told apart by its repo, its PR (null = main) and its id. */
class NotesDatabase(context: Context) : SQLiteOpenHelper(context, "notes.db", null, version) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE notes (
                ${NoteColumns.id} TEXT NOT NULL,
                ${NoteColumns.appId} TEXT NOT NULL DEFAULT '',
                ${NoteColumns.repo} TEXT NOT NULL,
                ${NoteColumns.prNumber} INTEGER,
                ${NoteColumns.branch} TEXT,
                ${NoteColumns.build} TEXT NOT NULL DEFAULT '',
                ${NoteColumns.route} TEXT NOT NULL DEFAULT '',
                ${NoteColumns.text} TEXT NOT NULL DEFAULT '',
                ${NoteColumns.components} TEXT NOT NULL DEFAULT '[]',
                ${NoteColumns.createdAt} INTEGER NOT NULL DEFAULT 0,
                ${NoteColumns.status} TEXT NOT NULL DEFAULT 'open',
                ${NoteColumns.device} TEXT
            )""",
        )
        db.execSQL("CREATE UNIQUE INDEX notes_key ON notes (${NoteColumns.repo}, IFNULL(${NoteColumns.prNumber}, -1), ${NoteColumns.id})")
        createWishlistRequests(db)
    }

    /**
     * Version 2 added the wishlist requests of the apps, version 3 the device of a note. Both steps can run again without harm: a build of a branch
     * that was made before the other had version 2 with only one of them.
     */
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        createWishlistRequests(db)
        if (!hasColumn(db, "notes", NoteColumns.device)) db.execSQL("ALTER TABLE notes ADD COLUMN ${NoteColumns.device} TEXT")
    }

    private fun hasColumn(db: SQLiteDatabase, table: String, column: String): Boolean =
        db.rawQuery("PRAGMA table_info($table)", null).use { cursor ->
            val name = cursor.getColumnIndexOrThrow("name")
            generateSequence { if (cursor.moveToNext()) cursor.getString(name) else null }.any { it == column }
        }

    private fun createWishlistRequests(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS ${WishlistRequestTable.name} (
                ${WishlistRequestColumns.id} TEXT NOT NULL PRIMARY KEY,
                ${WishlistRequestColumns.repo} TEXT NOT NULL,
                ${WishlistRequestColumns.title} TEXT NOT NULL,
                ${WishlistRequestColumns.text} TEXT NOT NULL DEFAULT '',
                ${WishlistRequestColumns.createdAt} INTEGER NOT NULL DEFAULT 0,
                ${WishlistRequestColumns.status} TEXT NOT NULL DEFAULT '${WishlistRequestStatus.Pending.column}',
                ${WishlistRequestColumns.fileName} TEXT,
                ${WishlistRequestColumns.error} TEXT
            )""",
        )
    }

    /** A build of another branch with a newer database was installed before this one: the data stays as it is. */
    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    companion object {
        private const val version = 3

        @Volatile
        private var instance: NotesDatabase? = null

        /** The one helper of the file: the provider and the wishlist processor are in one process and must not open it twice. */
        fun of(context: Context): NotesDatabase =
            instance ?: synchronized(this) { instance ?: NotesDatabase(context.applicationContext).also { instance = it } }
    }
}
