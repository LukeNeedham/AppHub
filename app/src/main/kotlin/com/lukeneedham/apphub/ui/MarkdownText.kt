package com.lukeneedham.apphub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.domain.Markdown
import com.lukeneedham.apphub.domain.MarkdownBlock
import com.lukeneedham.apphub.domain.MarkdownSpan
import com.lukeneedham.apphub.ui.theme.AppTheme

/** Draws [markdown] (headings, paragraphs, lists, quotes, code, bold, italic and links) in the colours and typeface of the app. */
@Composable
internal fun MarkdownText(markdown: String, modifier: Modifier = Modifier) {
    val blocks = remember(markdown) { Markdown.parse(markdown) }
    val colors = AppTheme.current.colors
    val font = AppTheme.current.typefaces.body
    val body = TextStyle(fontFamily = font, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp, color = colors.text.primary)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> Text(
                    annotated(block.spans),
                    style = body.copy(
                        fontSize = if (block.level <= 2) 16.sp else 14.sp,
                        lineHeight = if (block.level <= 2) 24.sp else 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                is MarkdownBlock.Paragraph -> Text(annotated(block.spans), style = body)
                is MarkdownBlock.ListItem -> Row(Modifier.padding(start = (12 * block.depth).dp)) {
                    Text(block.marker, style = body, color = colors.text.secondary, modifier = Modifier.width(24.dp))
                    Text(annotated(block.spans), style = body, modifier = Modifier.weight(1f))
                }
                is MarkdownBlock.Quote -> Row(Modifier.height(IntrinsicSize.Min)) {
                    Spacer(Modifier.width(3.dp).fillMaxHeight().background(colors.border))
                    Text(
                        annotated(block.spans),
                        style = body,
                        color = colors.text.secondary,
                        modifier = Modifier.padding(start = 10.dp),
                    )
                }
                is MarkdownBlock.Code -> Text(
                    block.text,
                    style = body.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 16.sp),
                    softWrap = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.card, RoundedCornerShape(8.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(10.dp),
                )
                MarkdownBlock.Rule -> HorizontalDivider(color = colors.border)
            }
        }
    }
}

@Composable
private fun annotated(spans: List<MarkdownSpan>): AnnotatedString {
    val colors = AppTheme.current.colors
    val linkStyle = TextLinkStyles(SpanStyle(color = colors.action, textDecoration = TextDecoration.Underline))
    val codeBackground = colors.border
    return remember(spans, linkStyle) {
        buildAnnotatedString {
            spans.forEach { span ->
                val style = SpanStyle(
                    fontWeight = if (span.bold) FontWeight.Bold else null,
                    fontStyle = if (span.italic) FontStyle.Italic else null,
                    fontFamily = if (span.code) FontFamily.Monospace else null,
                    background = if (span.code) codeBackground else Color.Unspecified,
                )
                withStyle(style) {
                    if (span.link != null) {
                        withLink(LinkAnnotation.Url(span.link, linkStyle)) { append(span.text) }
                    } else {
                        append(span.text)
                    }
                }
            }
        }
    }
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
