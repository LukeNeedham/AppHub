package com.lukeneedham.apphub.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.lukeneedham.apphub.domain.WishlistItem
import com.lukeneedham.apphub.ui.WishlistPageContent
import com.lukeneedham.apphub.ui.WishlistUiState
import com.lukeneedham.apphub.ui.theme.AppTheme

/** Rendered by CI to docs/screenshots/<position in order.txt>-WishlistPage.png. */
@Preview
@Composable
private fun WishlistPageScreenshot() {
    val state = WishlistUiState(
        isLoading = false,
        items = listOf(WishlistItem("dark-mode.md"), WishlistItem("offline-quiz.md"), WishlistItem("share-results.md")),
        expanded = setOf("offline-quiz.md"),
        texts = mapOf("offline-quiz.md" to "# Offline quiz\n\nThe quiz should work without a connection, with the flags kept on the device."),
    )
    AppTheme {
        WishlistPageContent(repo = "LukeNeedham/FlagTutor", state = state, onRefresh = {}, onAdd = {}, onTitleChange = {}, onDescriptionChange = {},
            onSave = {}, onCancel = {}, onToggle = {}, onStartEdit = {}, onEditTextChange = {}, onSaveEdit = {}, onCancelEdit = {}, onAskDelete = {}, onConfirmDelete = {}, onCancelDelete = {}, onBack = {},
        )
    }
}
