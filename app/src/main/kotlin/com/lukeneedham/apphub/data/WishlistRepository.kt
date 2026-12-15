package com.lukeneedham.apphub.data

import com.lukeneedham.apphub.domain.WISHLIST_DIR
import com.lukeneedham.apphub.domain.WishlistItem
import com.lukeneedham.apphub.domain.WishlistItemExistsException
import com.lukeneedham.apphub.domain.wishlistFileName
import com.lukeneedham.apphub.domain.wishlistFileText
import com.lukeneedham.apphub.domain.WishlistSource
import com.lukeneedham.apphub.domain.isWishlistItem

/** Reads the wishlist of a repo from its `wishlist/` directory on the default branch. */
class WishlistRepository(private val api: GithubApi) : WishlistSource {
    override suspend fun items(repo: String): List<WishlistItem> =
        api.wishlist(repo)
            .filter { it.type == "file" && it.name != null && isWishlistItem(it.name) }
            .map { WishlistItem(it.name!!) }
            .sortedBy { it.fileName.lowercase() }

    override suspend fun add(repo: String, title: String, description: String): WishlistItem {
        val fileName = wishlistFileName(title) ?: throw IllegalArgumentException("The title needs letters or digits")
        try {
            api.createFile(repo, "$WISHLIST_DIR/$fileName", wishlistFileText(title, description), "Add $fileName to the wishlist")
        } catch (e: FileExistsException) {
            throw WishlistItemExistsException(fileName)
        }
        return WishlistItem(fileName)
    }
}
