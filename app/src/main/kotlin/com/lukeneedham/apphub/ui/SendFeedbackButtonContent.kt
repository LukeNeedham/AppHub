package com.lukeneedham.apphub.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.ui.theme.AppTheme

/** The button that opens the review, and the review sheet while it is open. Stateless. */
@Composable
internal fun SendFeedbackButtonContent(state: SendFeedbackUiState, onOpen: () -> Unit, onSend: () -> Unit, onDismiss: () -> Unit) {
    CircleIconButton(icon = R.drawable.ic_claude, description = "Send feedback notes to Claude", onClick = onOpen, size = 36.dp)
    if (state.isSheetOpen) SendFeedbackSheet(state = state, onSend = onSend, onDismiss = onDismiss)
}

@Preview(showBackground = true)
@Composable
private fun Preview() {
    AppTheme {
        SendFeedbackButtonContent(state = SendFeedbackUiState(), onOpen = {}, onSend = {}, onDismiss = {})
    }
}
