package com.lukeneedham.apphub.ui

/** What the review sheet of [SendFeedbackButton] shows: exactly what is sent. */
// lint:ignore UI-1: the state of a component that any page can show, not of a page of its own
data class SendFeedbackUiState(
    /** The notes that will be sent, in order; empty when there is nothing to send. */
    val items: List<SendFeedbackItem> = emptyList(),
    /** Where they go, `owner/name` and the branch; null when [blocked]. */
    val target: String? = null,
    /** How many files the round has: the `.md` of each note and its images. */
    val fileCount: Int = 0,
    /** Why nothing can be sent (no open notes, notes of the main build and of a PR mixed); null when [items] can be. */
    val blocked: String? = null,
    /** There is no GitHub token in Settings, which the commit needs (Contents: read and write). */
    val tokenMissing: Boolean = false,
    val isSheetOpen: Boolean = false,
    val isSending: Boolean = false,
    val error: String? = null,
    /** Set once the round is on the branch: the screen opens Claude on it, then calls `onLaunched`. */
    val launch: ClaudeLaunch? = null,
) {
    val canSend: Boolean get() = blocked == null && items.isNotEmpty() && !tokenMissing && !isSending

    /** The number of notes as words: `1 note`, `3 notes`. */
    val countText: String get() = if (items.size == 1) "1 note" else "${items.size} notes"
}
