package com.lukeneedham.apphub.ui

import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.domain.FeedbackStatus

/** One note of the list, with whether it is ticked for the next feedback round. Only an open note can be ticked. */
data class FeedbackNoteItem(
    val note: FeedbackNote,
    val selected: Boolean,
) {
    /** Unique in the list, also when it holds the notes of several PRs (a note id is unique only within an app and PR). */
    val key: String get() = FeedbackNotesModel.keyOf(note)
    val selectable: Boolean get() = note.status == FeedbackStatus.Open
}

/** The notes of a PR, of the main build or of a whole app, newest first. */
data class FeedbackNotesUiState(
    val items: List<FeedbackNoteItem> = emptyList(),
) {
    /** The notes to send: the open ones that are ticked. */
    val selectedNotes: List<FeedbackNote> get() = items.filter { it.selected }.map { it.note }
}
