package com.lukeneedham.apphub.domain

// Same declarations as stream D's copy (docs/feedback-notes.md of ci-workflows is the contract).

enum class FeedbackStatus { Open, Sent, Done }

data class FeedbackBounds(val left: Int, val top: Int, val right: Int, val bottom: Int)

data class FeedbackComponent(
    val index: Int,
    val path: List<String>,
    val role: String?,
    val text: String?,
    val contentDescription: String?,
    val siblingIndex: Int,
    val bounds: FeedbackBounds,
    val componentImage: String?, // file name, <noteId>-c<index>.png
    val screenImage: String?,    // file name, <noteId>-c<index>-screen.png
)

data class FeedbackNote(
    val id: String,
    val appId: String,
    val repo: String,           // owner/name
    val prNumber: Int?,         // null = main build
    val branch: String?,
    val build: String,
    val route: String,
    val text: String,
    val components: List<FeedbackComponent>,
    val createdAt: Long,        // epoch millis
    val status: FeedbackStatus,
    val roundId: String?,
)
