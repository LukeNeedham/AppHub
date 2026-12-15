package com.lukeneedham.apphub.data

import com.lukeneedham.apphub.domain.WishlistItem
import com.lukeneedham.apphub.domain.WishlistSource
import com.lukeneedham.apphub.domain.isWishlistItem

/** Reads the wishlist of a repo from its `wishlist/` directory on the default branch. */
class WishlistRepository(private val api: GithubApi) : WishlistSource {
    override suspend fun items(repo: String): List<WishlistItem> =
        api.wishlist(repo)
            .filter { it.type == "file" && it.name != null && isWishlistItem(it.name) }
            .map { WishlistItem(it.name!!) }
            .sortedBy { it.fileName.lowercase() }
}
