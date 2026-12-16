package com.lukeneedham.apphub.data

import com.lukeneedham.apphub.domain.WISHLIST_DIR
import com.lukeneedham.apphub.domain.WishlistItem
import com.lukeneedham.apphub.domain.WishlistItemChangedException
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

    /** The sha of each item as last read, which a save has to name. */
    private val shas = mutableMapOf<String, String>()

    override suspend fun read(repo: String, item: WishlistItem): String {
        val file = api.fileContent(repo, "$WISHLIST_DIR/${item.fileName}")
        shas["$repo/${item.fileName}"] = file.sha
        return file.text
    }

    override suspend fun update(repo: String, item: WishlistItem, text: String) {
        val key = "$repo/${item.fileName}"
        val path = "$WISHLIST_DIR/${item.fileName}"
        val sha = shas[key] ?: api.fileContent(repo, path).sha
        try {
            api.updateFile(repo, path, text, sha, "Update ${item.fileName} on the wishlist")
        } catch (e: FileExistsException) {
            shas.remove(key)
            throw WishlistItemChangedException(item.fileName)
        }
        shas.remove(key)
    }

    override suspend fun delete(repo: String, item: WishlistItem) {
        val key = "$repo/${item.fileName}"
        val path = "$WISHLIST_DIR/${item.fileName}"
        // The sha is read again: a delete of a file changed meanwhile is refused, not forced
        val sha = shas[key] ?: api.fileContent(repo, path).sha
        try {
            api.deleteFile(repo, path, sha, "Remove ${item.fileName} from the wishlist")
        } catch (e: FileExistsException) {
            shas.remove(key)
            throw WishlistItemChangedException(item.fileName)
        }
        shas.remove(key)
    }
}
