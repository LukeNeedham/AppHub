package com.lukeneedham.apphub.domain

/** The addresses of the notes provider (docs/feedback-notes.md of ci-workflows). */
object NotesContract {
    const val authority = "com.lukeneedham.apphub.notes"
    const val permission = "com.lukeneedham.apphub.permission.NOTES"

    /** The query parameters of a URI: the app's repo and the PR (a number, or [mainPr]). */
    const val repoParameter = "repo"
    const val prParameter = "pr"
    const val mainPr = "main"

    fun prKey(prNumber: Int?): String = prNumber?.toString() ?: mainPr

    fun prNumberOf(key: String): Int? = key.toIntOrNull()
}
