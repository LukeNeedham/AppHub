package com.lukeneedham.apphub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AllWishlistsPage(onBack: () -> Unit) {
    val viewModel = koinViewModel<AllWishlistsViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AllWishlistsPageContent(
        state = state,
        onRefresh = viewModel::refresh,
        onToggle = viewModel::toggle,
        onBack = onBack,
    )
}
