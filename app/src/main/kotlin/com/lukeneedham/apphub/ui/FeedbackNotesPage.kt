package com.lukeneedham.apphub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.lukeneedham.apphub.domain.FeedbackStatus
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lukeneedham.apphub.domain.FeedbackNote
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The feedback notes of one app, of every PR and of the main build. [sendSlot] draws the button that sends the ticked notes (the sending stream's
 * `SendFeedbackButton`); the router passes it.
 */
@Composable
fun FeedbackNotesPage(
    repo: String,
    onBack: () -> Unit,
    sendSlot: @Composable (selected: List<FeedbackNote>) -> Unit = {},
) {
    val viewModel = koinViewModel<FeedbackNotesViewModel>(parameters = { parametersOf(repo) })
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var status by rememberSaveable { mutableStateOf(FeedbackStatus.Open) }
    FeedbackNotesPageContent(
        repo = repo,
        state = state,
        loadImage = viewModel::readImage,
        onSelectedChange = viewModel::setSelected,
        onEdit = viewModel::edit,
        onDelete = viewModel::delete,
        onBack = onBack,
        sendSlot = sendSlot,
        selectedStatus = status,
        onSelectedStatusChange = { status = it },
    )
}
