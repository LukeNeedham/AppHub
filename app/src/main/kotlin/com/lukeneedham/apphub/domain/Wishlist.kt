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

    /**
     * Adds an item titled [title], with [description] as its text, to the wishlist of [repo] (a commit on its default branch)
     * and returns it. Throws [InvalidTokenException] or [MissingPermissionException] when the token may not write to the repo,
     * [WishlistItemExistsException] when there is an item of that name already, and an `IOException` otherwise.
     */
    suspend fun add(repo: String, title: String, description: String): WishlistItem

    /** The full Markdown text of [item] of [repo]. */
    suspend fun read(repo: String, item: WishlistItem): String

    /** Replaces the text of [item] of [repo] with [text] (a commit on its default branch). Throws as [add] does, and [WishlistItemChangedException] when it was changed meanwhile. */
    suspend fun update(repo: String, item: WishlistItem, text: String)

    /** Deletes [item] from the wishlist of [repo] (a commit on its default branch). Throws as [update] does. */
    suspend fun delete(repo: String, item: WishlistItem)
}

/** The item was changed in the repo since it was read. */
class WishlistItemChangedException(val fileName: String) : Exception("$fileName was changed in the repo since it was read")

/** The wishlist already has a file of that name. */
class WishlistItemExistsException(val fileName: String) : Exception("There is already a wishlist item named $fileName")

/** The file name of an item called [title]: lower case words joined by hyphens, `Dark mode!` is `dark-mode.md`. Null when nothing is left of it. */
fun wishlistFileName(title: String): String? {
    val slug = title.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(MAX_SLUG_LENGTH).trim('-')
    return if (slug.isEmpty()) null else "$slug.md"
}

/** The text of the file of an item: its title as the heading, then what is wanted. */
fun wishlistFileText(title: String, description: String): String {
    val body = description.trim()
    return "# ${title.trim()}\n" + if (body.isEmpty()) "" else "\n$body\n"
}

/** The title of an item written as [text]: its first few words. */
fun wishlistTitle(text: String): String =
    text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(TITLE_WORDS).joinToString(" ")

private const val TITLE_WORDS = 6

private const val MAX_SLUG_LENGTH = 60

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
