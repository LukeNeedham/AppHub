package com.lukeneedham.apphub.domain

/** The rows a call may touch: what the URI asks for, the caller's own selection, and, for an app, only the notes of its own repo. */
object NotesFilter {
    /**
     * The `WHERE` of a call and its arguments. With a [callerRepo] (the caller is an app) the rows are always those of that repo, whatever repo the URI names;
     * AppHub itself ([callerRepo] null) may name any. [prParameter] is a PR number or [NotesContract.mainPr].
     */
    fun where(
        callerRepo: String?,
        repoParameter: String?,
        prParameter: String?,
        selection: String?,
        selectionArgs: Array<String>?,
    ): Pair<String?, Array<String>?> {
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()
        (callerRepo ?: repoParameter)?.let {
            clauses += "${NoteColumns.repo} = ?"
            args += it
        }
        prParameter?.let { pr ->
            if (pr == NotesContract.mainPr) {
                clauses += "${NoteColumns.prNumber} IS NULL"
            } else {
                clauses += "${NoteColumns.prNumber} = ?"
                args += pr
            }
        }
        if (!selection.isNullOrBlank()) clauses += "($selection)"
        args += selectionArgs.orEmpty()
        return (clauses.joinToString(" AND ").ifEmpty { null }) to (args.toTypedArray().takeIf { it.isNotEmpty() })
    }
}
