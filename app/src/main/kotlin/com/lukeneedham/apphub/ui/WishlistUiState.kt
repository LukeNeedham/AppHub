package com.lukeneedham.apphub.ui

import com.lukeneedham.apphub.domain.WishlistItem

data class WishlistUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val items: List<WishlistItem> = emptyList(),
)
