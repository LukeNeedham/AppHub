package com.lukeneedham.apphub.ui

import com.lukeneedham.apphub.domain.WishlistItem
import com.lukeneedham.apphub.domain.wishlistFileName
import com.lukeneedham.apphub.domain.wishlistTitle

data class WishlistUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val items: List<WishlistItem> = emptyList(),
    /** The form for a new item, which is always there. */
    val draft: WishlistDraft = WishlistDraft(),
    /** The file names of the items that are open. */
    val expanded: Set<String> = emptySet(),
    /** The full text of the items that are open, by file name, once read. */
    val texts: Map<String, String> = emptyMap(),
    /** The file names of the items whose text is being read. */
    val reading: Set<String> = emptySet(),
    /** The edit in progress, or null. */
    val edit: WishlistEdit? = null,
    /** The item whose deletion is being confirmed, or null. */
    val deleting: WishlistDelete? = null,
    /** Why an item's text could not be read, by file name. */
    val readErrors: Map<String, String> = emptyMap(),
)

/** The text of the item [fileName] being edited. */
data class WishlistEdit(
    val fileName: String,
    val text: String,
    val isSaving: Boolean = false,
    val error: String? = null,
) {
    val canSave: Boolean get() = !isSaving && text.isNotBlank()
}

/** The item [fileName] that is being deleted, once the user confirms. */
data class WishlistDelete(
    val fileName: String,
    val isDeleting: Boolean = false,
    val error: String? = null,
)

/** A new item being written; its title is the first words of [text]. */
data class WishlistDraft(
    val text: String = "",
    val isSaving: Boolean = false,
    val error: String? = null,
) {
    /** The title has to leave a file name. */
    val canSave: Boolean get() = !isSaving && wishlistFileName(wishlistTitle(text)) != null
}
