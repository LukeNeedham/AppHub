package com.lukeneedham.apphub.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.lukeneedham.apphub.ui.theme.AppTheme

/** The bottom sheet around [SendFeedbackSheetContent]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SendFeedbackSheet(state: SendFeedbackUiState, onSend: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        SendFeedbackSheetContent(state = state, onSend = onSend, onCancel = onDismiss)
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview() {
    AppTheme {
        SendFeedbackSheet(
            state = SendFeedbackUiState(items = listOf(SendFeedbackItem("n1", "The Save button is hidden", imageCount = 2)), target = "LukeNeedham/FlagTutor, branch claude/fix", fileCount = 3, isSheetOpen = true),
            onSend = {},
            onDismiss = {},
        )
    }
}
