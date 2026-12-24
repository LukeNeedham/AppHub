package com.lukeneedham.apphub.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.lukeneedham.apphub.domain.NoteColumns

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
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version 2: the device of a note. Notes written before have none
        if (oldVersion < 2) db.execSQL("ALTER TABLE notes ADD COLUMN ${NoteColumns.device} TEXT")
    }

    /** A build of another branch with a newer database was installed before this one: the data stays as it is. */
    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    private companion object {
        const val version = 2
    }
}
