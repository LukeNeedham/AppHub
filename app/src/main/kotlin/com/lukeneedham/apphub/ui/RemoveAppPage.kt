package com.lukeneedham.apphub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun RemoveAppPage(
    repo: String,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val viewModel = koinViewModel<RemoveAppViewModel>(parameters = { parametersOf(repo) })
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // The user leaves for GitHub to delete the repo and comes back: look again then
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.recheck() }
    RemoveAppPageContent(
        state = state,
        onCleanUp = viewModel::cleanUp,
        onOpenSettings = onOpenSettings,
        onBack = onBack,
    )
}
