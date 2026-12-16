package com.lukeneedham.apphub.ui

import com.lukeneedham.apphub.domain.WishlistItem

/** The wishlist items of one app. */
data class AppWishlist(val repo: String, val items: List<WishlistItem>)

data class AllWishlistsUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    /** Only the apps that have items, in the order of the apps. */
    val apps: List<AppWishlist> = emptyList(),
    /** The open items, as `repo/fileName`. */
    val expanded: Set<String> = emptySet(),
    /** The text of the open items by `repo/fileName`, once read. */
    val texts: Map<String, String> = emptyMap(),
)

/** The key of [item] of [repo] in the maps of [AllWishlistsUiState]. */
fun wishlistKey(repo: String, item: WishlistItem): String = "$repo/${item.fileName}"
