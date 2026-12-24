package com.lukeneedham.apphub.ui.theme

import androidx.compose.runtime.Composable
import com.lukeneedham.common.ui.DebugTheme
import com.lukeneedham.common.ui.DebugRoot

/**
 * [DebugRoot] with the shared library's debug pages themed to match the app's
 * theme. Place it inside the app's theme, since it reads the colours and font from there.
 */
@Composable
fun ProvideAppDebugSettings(content: @Composable () -> Unit) {
    val colors = AppTheme.current.colors
    DebugRoot(
        theme = DebugTheme(
            background = colors.background,
            onBackground = colors.text.primary,
            surface = colors.card,
            onSurface = colors.text.secondary,
            primary = colors.accent.background,
            onPrimary = colors.accent.text,
            outline = colors.border,
            error = colors.status.failed,
            warning = colors.status.stale,
            fontFamily = AppTheme.current.typefaces.body,
        ),
        content = content,
    )
}
