package com.lukeneedham.apphub.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.lukeneedham.apphub.domain.FeedbackBounds
import com.lukeneedham.apphub.domain.FeedbackComponent
import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.domain.FeedbackStatus
import com.lukeneedham.apphub.ui.FeedbackNoteItem
import com.lukeneedham.apphub.ui.FeedbackNotesPageContent
import com.lukeneedham.apphub.ui.FeedbackNotesUiState
import com.lukeneedham.apphub.ui.theme.AppTheme

/** Rendered by CI to docs/screenshots/<position in order.txt>-FeedbackNotesPage.png. */
@Preview
@Composable
private fun FeedbackNotesPageScreenshot() {
    fun note(id: String, pr: Int?, text: String, status: FeedbackStatus, components: List<FeedbackComponent> = emptyList()) = FeedbackNote(
        id = id, appId = "flagtutor", repo = "LukeNeedham/FlagTutor", prNumber = pr, branch = pr?.let { "claude/quiz" }, build = "1.4.0",
        route = "QuizPage", text = text, components = components, createdAt = 1_782_000_000_000, status = status,
        roundId = if (status == FeedbackStatus.Open) null else "20261224-153000",
    )
    val save = FeedbackComponent(1, listOf("QuizPage", "Column", "Button 'Save'"), "Button", "Save", null, 2, FeedbackBounds(0, 0, 10, 10), null, null)
    val state = FeedbackNotesUiState(
        listOf(
            FeedbackNoteItem(note("n2", 12, "The Save button is cut off on small screens.", FeedbackStatus.Open, listOf(save)), selected = true),
            FeedbackNoteItem(note("n1", 12, "The flag of Chad looks like the flag of Romania.", FeedbackStatus.Sent), selected = false),
            FeedbackNoteItem(note("n4", null, "The splash screen flashes white.", FeedbackStatus.Done), selected = false),
        ),
    )
    AppTheme {
        FeedbackNotesPageContent(
            repo = "LukeNeedham/FlagTutor", state = state, loadImage = { _, _ -> null },
            onSelectedChange = { _, _ -> }, onEdit = { _, _ -> }, onDelete = {}, onBack = {},
        )
    }
}
