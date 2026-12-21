package com.lukeneedham.apphub.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.mikepenz.markdown.compose.Markdown
import com.mikepenz.markdown.model.DefaultMarkdownColors
import com.mikepenz.markdown.model.DefaultMarkdownTypography
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * Draws [markdown] with the Markdown library, which is given every colour and text style here from [AppTheme]: it never reads `MaterialTheme`
 * (the library's core artifact has no Material dependency).
 */
@Composable
internal fun MarkdownText(markdown: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.current.colors
    val font = AppTheme.current.typefaces.body
    val markdownColors = remember(colors) {
        DefaultMarkdownColors(
            text = colors.text.primary,
            codeBackground = colors.card,
            inlineCodeBackground = colors.border,
            dividerColor = colors.border,
            tableBackground = colors.card,
        )
    }
    val typography = remember(colors, font) {
        val text = TextStyle(fontFamily = font, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp, color = colors.text.primary)
        val code = text.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 16.sp)
        fun heading(size: Int, line: Int) = text.copy(fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.SemiBold)
        DefaultMarkdownTypography(
            h1 = heading(18, 26),
            h2 = heading(16, 24),
            h3 = heading(14, 20),
            h4 = heading(14, 20),
            h5 = heading(14, 20),
            h6 = heading(14, 20),
            text = text,
            code = code,
            inlineCode = code,
            quote = text.copy(fontStyle = FontStyle.Italic, color = colors.text.secondary),
            paragraph = text,
            ordered = text,
            bullet = text,
            list = text,
            textLink = TextLinkStyles(style = SpanStyle(color = colors.action, textDecoration = TextDecoration.Underline)),
            table = text,
        )
    }
    Markdown(
        content = markdown,
        colors = markdownColors,
        typography = typography,
        modifier = modifier.fillMaxWidth(),
    )
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        MarkdownText(
            """
            Search now notices when an app is installed, updated or removed.

            - **The bug:** the list was loaded once, in `Bar`.
            - The fix: see [the PR](https://github.com/LukeNeedham/Bar/pull/63).

            1. First
            2. Second *step*

            > A quote

            ```
            val x = 1
            ```
            """.trimIndent(),
        )
    }
}
