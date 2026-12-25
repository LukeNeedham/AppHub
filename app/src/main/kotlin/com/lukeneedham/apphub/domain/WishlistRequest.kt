package com.lukeneedham.apphub.domain

/**
 * A request, made by an app that AppHub installed, to add one item to the wishlist of [repo] (`docs/wishlist.md#adding-an-item-from-an-app` of ci-workflows).
 * AppHub holds the token and makes the commit; the app only asks and reads the outcome.
 */
data class WishlistRequest(
    val id: String,
    val repo: String,
    val title: String,
    val text: String,
    val createdAt: Long,
    val status: WishlistRequestStatus = WishlistRequestStatus.Pending,
    val fileName: String? = null,
    val error: String? = null,
)

/** Where a [WishlistRequest] is. [column] is the word stored and shown to the apps. */
enum class WishlistRequestStatus(val column: String) {
    /** Waiting: no signal, no token, or not got to yet. It is tried again. */
    Pending("pending"),

    /** The item is committed to the wishlist of the repo. */
    Added("added"),

    /** Never tried again: the repo is not an app, the title has no letters, or another item of that name exists. */
    Failed("failed"),
    ;

    companion object {
        /** An unknown word (written by a newer build) is pending, never a crash. */
        fun of(column: String?): WishlistRequestStatus = entries.firstOrNull { it.column == column } ?: Pending
    }
}
