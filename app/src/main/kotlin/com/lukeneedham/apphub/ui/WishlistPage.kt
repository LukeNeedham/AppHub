package com.lukeneedham.apphub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun WishlistPage(
    repo: String,
    onBack: () -> Unit,
) {
    val viewModel = koinViewModel<WishlistViewModel>(parameters = { parametersOf(repo) })
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WishlistPageContent(
        repo = repo,
        state = state,
        onRefresh = viewModel::refresh,
        onDraftTextChange = viewModel::onDraftTextChange,
        onSave = viewModel::save,
        onDiscard = viewModel::discardDraft,
        onToggle = viewModel::toggle,
        onStartEdit = viewModel::startEdit,
        onEditTextChange = viewModel::onEditTextChange,
        onSaveEdit = viewModel::saveEdit,
        onCancelEdit = viewModel::cancelEdit,
        onAskDelete = viewModel::askDelete,
        onConfirmDelete = viewModel::confirmDelete,
        onCancelDelete = viewModel::cancelDelete,
        onBack = onBack,
    )
}
