package com.lukeneedham.apphub.ui

import com.lukeneedham.apphub.domain.FeedbackBounds
import com.lukeneedham.apphub.domain.FeedbackComponent
import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.domain.FeedbackStatus

/** Mock feedback notes for the previews of the composables that list them (the README screenshots own their data instead). */
internal object FeedbackNotesMockData {
    fun items(): List<FeedbackNoteItem> = listOf(
        FeedbackNoteItem(note("n3", "The score is not shown after the last question.", FeedbackStatus.Open, withComponent = false), selected = true),
        FeedbackNoteItem(note("n2", "The Save button is cut off on small screens.", FeedbackStatus.Open, withComponent = true), selected = false),
        FeedbackNoteItem(note("n1", "The flag of Chad looks like the flag of Romania.", FeedbackStatus.Sent, withComponent = false), selected = false),
        FeedbackNoteItem(note("n0", "The timer keeps running on the results page.", FeedbackStatus.Done, withComponent = false), selected = false),
    )

    private fun note(id: String, text: String, status: FeedbackStatus, withComponent: Boolean) = FeedbackNote(
        id = id, appId = "flagtutor", repo = "LukeNeedham/FlagTutor", prNumber = 12, branch = "claude/quiz", build = "1.4.0", route = "QuizPage",
        text = text,
        components = if (withComponent) {
            listOf(
                FeedbackComponent(
                    1, listOf("QuizPage", "Column", "Button 'Save'"), "Button", "Save", null, 2, FeedbackBounds(0, 0, 10, 10),
                    "c1.png", "c1-screen.png",
                ),
            )
        } else {
            emptyList()
        },
        createdAt = 1_782_000_000_000 + id.length, status = status,
    )
}
