package com.lukeneedham.apphub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/** The page that creates a project: the last page of Home, after the apps. */
@Composable
fun NewAppPage(
    onOpenSettings: () -> Unit,
) {
    val viewModel = koinViewModel<NewAppViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    NewAppPageContent(
        state = state,
        onNameChange = viewModel::onNameChange,
        onStackChange = viewModel::onStackChange,
        onPrivateChange = viewModel::onPrivateChange,
        onCreate = viewModel::create,
        onDismissResult = viewModel::dismissResult,
        onOpenSettings = onOpenSettings,
    )
}
