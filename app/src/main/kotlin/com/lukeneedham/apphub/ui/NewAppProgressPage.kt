package com.lukeneedham.apphub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The progress of the creation of one project. Back returns to Home, on that project. */
@Composable
fun NewAppProgressPage(name: String, onBack: () -> Unit) {
    val viewModel = koinViewModel<NewAppProgressViewModel>(parameters = { parametersOf(name) })
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    NewAppProgressPageContent(state = state, onRetry = viewModel::retry, onBack = onBack)
}
