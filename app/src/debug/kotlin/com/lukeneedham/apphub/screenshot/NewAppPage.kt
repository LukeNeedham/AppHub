package com.lukeneedham.apphub.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.lukeneedham.apphub.domain.NewAppStack
import com.lukeneedham.apphub.ui.NewAppPageContent
import com.lukeneedham.apphub.ui.NewAppUiState
import com.lukeneedham.apphub.ui.theme.AppTheme

/** Rendered by CI to docs/screenshots/<position in order.txt>-NewAppPage.png. */
@Preview
@Composable
private fun NewAppPageScreenshot() {
    val state = NewAppUiState(
        signedIn = true,
        hasCreationToken = true,
        name = "LyricTutor",
        stack = NewAppStack.Kmp,
    )
    AppTheme {
        NewAppPageContent(
            state = state,
            onNameChange = {},
            onStackChange = {},
            onPrivateChange = {},
            onCreate = {},
            onOpenSettings = {},
        )
    }
}
