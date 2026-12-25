package com.lukeneedham.apphub.domain

/** The columns of the wishlist route of the provider: the field names of [WishlistRequest], as in `docs/wishlist.md` of ci-workflows. */
object WishlistRequestColumns {
    const val id = "id"
    const val repo = "repo"
    const val title = "title"
    const val text = "text"
    const val createdAt = "createdAt"
    const val status = "status"
    const val fileName = "fileName"
    const val error = "error"

    val all = listOf(id, repo, title, text, createdAt, status, fileName, error)

    /** What an app may send: the rest is AppHub's to write. */
    val fromApps = listOf(id, repo, title, text, createdAt)

    const val maxTitleLength = 200
    const val maxTextLength = 20_000
}
