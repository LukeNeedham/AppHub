package com.lukeneedham.apphub.domain

/** Where the wishlist requests of the apps are kept. */
interface WishlistRequestStore {
    /** The requests that wait, oldest first. */
    suspend fun pending(): List<WishlistRequest>

    suspend fun setAdded(id: String, fileName: String)

    /** The request will not be tried again. */
    suspend fun setFailed(id: String, error: String)

    /** The request stays pending; [error] says why it is not added yet. */
    suspend fun setWaiting(id: String, error: String)
}
