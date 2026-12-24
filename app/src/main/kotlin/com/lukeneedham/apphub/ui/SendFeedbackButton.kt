package com.lukeneedham.apphub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import com.lukeneedham.apphub.domain.FeedbackNote
import androidx.compose.ui.tooling.preview.Preview
import com.lukeneedham.apphub.ui.theme.AppTheme
import org.koin.compose.viewmodel.koinViewModel

/**
 * Sends the open notes of [notes] (the notes of one PR) to Claude: a button that opens a review of exactly what will be sent, and on
 * confirmation commits the round to the PR's branch, opens Claude Code on it and copies the prompt (as the wishlist does).
 */
@Composable
fun SendFeedbackButton(notes: List<FeedbackNote>) {
    // lint:ignore VM-1: a self-contained component that sends the notes of whichever page shows it; it has no page of its own to request the ViewModel
    val viewModel = koinViewModel<SendFeedbackViewModel>()
    val state by viewModel.uiState.collectAsState()
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(notes) { viewModel.setNotes(notes) }
    LaunchedEffect(state.launch) {
        state.launch?.let { launch ->
            // The link may not fill the prompt in everywhere, so it is on the clipboard as well
            clipboard.setText(AnnotatedString(launch.prompt))
            uriHandler.openUri(launch.url)
            viewModel.onLaunched()
        }
    }
    SendFeedbackButtonContent(state = state, onOpen = viewModel::openSheet, onSend = viewModel::send, onDismiss = viewModel::closeSheet)
}

@Preview(showBackground = true)
@Composable
// lint:ignore PRV-3: the real button needs Koin for its ViewModel, so the preview shows its stateless content
private fun Preview() {
    AppTheme {
        SendFeedbackButtonContent(state = SendFeedbackUiState(), onOpen = {}, onSend = {}, onDismiss = {})
    }
}
