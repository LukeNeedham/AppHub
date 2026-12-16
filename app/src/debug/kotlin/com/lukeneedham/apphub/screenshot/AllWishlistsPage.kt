package com.lukeneedham.apphub.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.lukeneedham.apphub.domain.WishlistItem
import com.lukeneedham.apphub.ui.AllWishlistsPageContent
import com.lukeneedham.apphub.ui.AllWishlistsUiState
import com.lukeneedham.apphub.ui.AppWishlist
import com.lukeneedham.apphub.ui.theme.AppTheme

/** Rendered by CI to docs/screenshots/<position in order.txt>-AllWishlistsPage.png. */
@Preview
@Composable
private fun AllWishlistsPageScreenshot() {
    val state = AllWishlistsUiState(
        isLoading = false,
        apps = listOf(
            AppWishlist("LukeNeedham/FlagTutor", listOf(WishlistItem("dark-mode.md"), WishlistItem("offline-quiz.md"), WishlistItem("share-results.md"))),
            AppWishlist("LukeNeedham/AppHub", listOf(WishlistItem("nav-animation.md"), WishlistItem("app-badge-stale.md"))),
        ),
        expanded = setOf("LukeNeedham/FlagTutor/offline-quiz.md"),
        texts = mapOf("LukeNeedham/FlagTutor/offline-quiz.md" to "# Offline quiz\n\nThe quiz should work without a connection."),
    )
    AppTheme {
        AllWishlistsPageContent(state = state, onRefresh = {}, onToggle = { _, _ -> }, onOpenWishlist = {}, onBack = {})
    }
}
