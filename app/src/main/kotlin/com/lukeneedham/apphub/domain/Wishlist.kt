package com.lukeneedham.apphub.domain

import java.net.URLEncoder

/** The directory of an app's repo that holds its wishlist: one Markdown file per wanted feature or change (`docs/wishlist.md` in ci-workflows). */
const val WISHLIST_DIR = "wishlist"

/** One wishlist item, by the name of its file in [WISHLIST_DIR], such as `dark-mode.md`. */
data class WishlistItem(val fileName: String) {
    /** The file name as words: `dark-mode.md` is "Dark mode". */
    val title: String
        get() = fileName.removeSuffix(".md").replace('-', ' ').replace('_', ' ').trim()
            .replaceFirstChar { it.uppercase() }
}

/** Where the wishlist of a repo comes from. */
interface WishlistSource {
    /** The items of the wishlist of [repo] (`owner/name`), by file name; empty when it has none. */
    suspend fun items(repo: String): List<WishlistItem>
}

/** Whether [fileName], an entry of the wishlist directory, is an item: a Markdown file that is not a README. */
fun isWishlistItem(fileName: String): Boolean =
    fileName.endsWith(".md", ignoreCase = true) && !fileName.equals("README.md", ignoreCase = true) && !fileName.startsWith(".")

/** The prompt that starts a Claude session on [item] of [repo]: it must also tell Claude to remove the item when the work is done. */
fun wishlistPrompt(repo: String, item: WishlistItem): String =
    "Pick up the wishlist item named ${item.fileName} in the repo $repo: read $WISHLIST_DIR/${item.fileName}, then implement it. " +
        "When the work is implemented, remove $WISHLIST_DIR/${item.fileName} from the repo in the same pull request, " +
        "so the PR that implements the item also removes it from the wishlist."

/** The link that opens Claude Code on the web with [prompt] filled in. */
fun claudeSessionUrl(repo: String, prompt: String): String =
    "https://claude.ai/code?repo=${encode(repo)}&prompt=${encode(prompt)}"

private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
