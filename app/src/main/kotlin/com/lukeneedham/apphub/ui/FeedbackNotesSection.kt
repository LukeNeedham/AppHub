package com.lukeneedham.apphub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * The feedback notes of a PR, of the main build or of an app. [sendSlot] is drawn beside the header and gets the notes that are ticked (the open ones
 * the tester left ticked): the button that sends them is another composable. [showPullRequest] adds the PR to each note, for a list of several PRs.
 * Draws nothing without notes, except for the slot-less header.
 */
@Composable
internal fun FeedbackNotesSection(
    state: FeedbackNotesUiState,
    loadImage: suspend (FeedbackNote, String) -> ByteArray?,
    onSelectedChange: (key: String, selected: Boolean) -> Unit,
    onEdit: (key: String, text: String) -> Unit,
    onDelete: (key: String) -> Unit,
    modifier: Modifier = Modifier,
    showPullRequest: Boolean = false,
    sendSlot: @Composable (selected: List<FeedbackNote>) -> Unit = {},
) {
    if (state.items.isEmpty()) return
    val colors = AppTheme.current.colors
    val font = AppTheme.current.typefaces.body
    // Only an open note can be sent: a list of sent or done notes has no ticks and no send button
    val canSend = state.items.any { it.selectable }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Feedback notes", style = TextStyle(fontFamily = font, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp))
                if (canSend) {
                    Text(
                        "${state.selectedNotes.size} of ${state.items.size} ticked to send",
                        style = TextStyle(fontFamily = font, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
                        color = colors.text.secondary,
                    )
                }
            }
            if (canSend) sendSlot(state.selectedNotes)
        }
        state.items.forEach { item ->
            FeedbackNoteCard(
                item = item,
                pullRequestLabel = if (showPullRequest) item.note.prNumber?.let { "PR #$it" } ?: "Main build" else null,
                loadImage = loadImage,
                onSelectedChange = { onSelectedChange(item.key, it) },
                onEdit = { onEdit(item.key, it) },
                onDelete = { onDelete(item.key) },
            )
        }
    }
}

@Preview
@Composable
private fun PreviewNothingToSend() {
    AppTheme {
        FeedbackNotesSection(
            state = FeedbackNotesUiState(FeedbackNotesMockData.items().filter { !it.selectable }),
            loadImage = { _, _ -> null },
            onSelectedChange = { _, _ -> },
            onEdit = { _, _ -> },
            onDelete = {},
        )
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        FeedbackNotesSection(
            state = FeedbackNotesUiState(FeedbackNotesMockData.items()),
            loadImage = { _, _ -> null },
            onSelectedChange = { _, _ -> },
            onEdit = { _, _ -> },
            onDelete = {},
        )
    }
}
