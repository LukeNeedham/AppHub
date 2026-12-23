package com.lukeneedham.apphub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/** The page that creates a project: the last page of Home, after the apps. [onCreated] opens the progress page of the project started. */
@Composable
fun NewAppPage(
    onOpenSettings: () -> Unit,
    onCreated: (String) -> Unit,
) {
    val viewModel = koinViewModel<NewAppViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.created.collect(onCreated) }
    NewAppPageContent(
        state = state,
        onNameChange = viewModel::onNameChange,
        onStackChange = viewModel::onStackChange,
        onPrivateChange = viewModel::onPrivateChange,
        onCreate = viewModel::create,
        onOpenSettings = onOpenSettings,
    )
}
