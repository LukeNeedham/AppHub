package com.lukeneedham.apphub.domain

/** The columns of the notes provider: the field names of the note, `components` being a JSON string. */
object NoteColumns {
    const val id = "id"
    const val appId = "appId"
    const val repo = "repo"
    const val prNumber = "prNumber"
    const val branch = "branch"
    const val build = "build"
    const val route = "route"
    const val text = "text"
    const val components = "components"
    const val createdAt = "createdAt"
    const val status = "status"
    const val roundId = "roundId"

    val all = listOf(id, appId, repo, prNumber, branch, build, route, text, components, createdAt, status, roundId)
}
