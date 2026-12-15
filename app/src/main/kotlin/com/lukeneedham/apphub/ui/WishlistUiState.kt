package com.lukeneedham.apphub.ui

import com.lukeneedham.apphub.domain.WishlistItem
import com.lukeneedham.apphub.domain.wishlistFileName

data class WishlistUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val items: List<WishlistItem> = emptyList(),
    /** The form for a new item, or null while it is closed. */
    val draft: WishlistDraft? = null,
)

/** A new item being written. */
data class WishlistDraft(
    val title: String = "",
    val description: String = "",
    val isSaving: Boolean = false,
    val error: String? = null,
) {
    /** The title has to leave a file name. */
    val canSave: Boolean get() = !isSaving && wishlistFileName(title) != null
}
