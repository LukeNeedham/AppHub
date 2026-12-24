package com.lukeneedham.apphub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * What the review shows before the round is sent: the notes, where they go, a missing token or the reason nothing can be sent, and the
 * progress or error of the commit. Stateless.
 */
@Composable
internal fun SendFeedbackSheetContent(state: SendFeedbackUiState, onSend: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.current.colors
    val body = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp)
    val caption = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp)
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            if (state.items.isEmpty()) "Send feedback" else "Send ${state.countText} to Claude",
            style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp),
        )
        if (state.blocked != null) {
            Text(state.blocked, style = body, color = colors.text.secondary)
        } else {
            Text(
                "Each note gets its own directory of feedback items (${state.fileCount} files in all), committed together to ${state.target}. A note that was sent before is replaced. Then Claude opens on them, and the prompt is copied.",
                style = caption,
                color = colors.text.secondary,
            )
            state.items.forEach { item ->
                Column {
                    Text("${item.id}: ${item.summary}", style = body.copy(fontWeight = FontWeight.Medium))
                    if (item.imageCount > 0) Text("${item.imageCount} images", style = caption, color = colors.text.secondary)
                }
            }
        }
        if (state.tokenMissing) {
            Text("Sending needs a GitHub token. In Settings, add one with Contents: read and write.", style = caption, color = colors.status.failed)
        }
        state.error?.let { Text(it, style = caption, color = colors.status.failed) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onCancel, enabled = !state.isSending) { Text("Cancel") }
            if (state.blocked == null) {
                Button(onClick = onSend, enabled = state.canSend) {
                    if (state.isSending) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Sending…", modifier = Modifier.padding(start = 8.dp))
                    } else {
                        Text("Send ${state.countText}")
                    }
                }
            }
        }
    }
}

private val previewItems = listOf(
    SendFeedbackItem("n1", "The Save button is hidden behind the keyboard", imageCount = 2),
    SendFeedbackItem("n2", "Title is cut off", imageCount = 0),
)

@Preview(showBackground = true)
@Composable
private fun Preview() {
    AppTheme {
        SendFeedbackSheetContent(
            state = SendFeedbackUiState(items = previewItems, target = "LukeNeedham/FlagTutor, branch claude/fix", fileCount = 4, isSheetOpen = true),
            onSend = {},
            onCancel = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewSending() {
    AppTheme {
        SendFeedbackSheetContent(
            state = SendFeedbackUiState(items = previewItems, target = "LukeNeedham/FlagTutor, branch claude/fix", fileCount = 4, isSending = true),
            onSend = {},
            onCancel = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewErrorAndNoToken() {
    AppTheme {
        SendFeedbackSheetContent(
            state = SendFeedbackUiState(
                items = previewItems,
                target = "LukeNeedham/FlagTutor, branch claude/fix",
                fileCount = 4,
                tokenMissing = true,
                error = "Your token cannot write to this repo. In Settings, use a token with Contents: read and write.",
            ),
            onSend = {},
            onCancel = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewMainBuild() {
    AppTheme {
        SendFeedbackSheetContent(
            state = SendFeedbackUiState(blocked = "Notes of the main build cannot be sent: there is no pull request branch to put them on. Test a pull request build to send feedback."),
            onSend = {},
            onCancel = {},
        )
    }
}
