package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.Markdown
import com.lukeneedham.apphub.domain.MarkdownBlock
import com.lukeneedham.apphub.domain.MarkdownSpan
import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownTest {

    @Test
    fun boldItalicAndCodeAreSpans() {
        assertEquals(
            listOf(
                MarkdownSpan("The bug:", bold = true),
                MarkdownSpan(" a "),
                MarkdownSpan("list", italic = true),
                MarkdownSpan(" in "),
                MarkdownSpan("Bar", code = true),
            ),
            Markdown.parseInline("**The bug:** a *list* in `Bar`"),
        )
    }

    @Test
    fun aLinkKeepsItsTarget() {
        assertEquals(
            listOf(MarkdownSpan("see "), MarkdownSpan("the PR", link = "https://x.y/1")),
            Markdown.parseInline("see [the PR](https://x.y/1)"),
        )
    }

    @Test
    fun anUnclosedMarkerAndSnakeCaseStayPlain() {
        assertEquals(listOf(MarkdownSpan("a **b and snake_case_name")), Markdown.parseInline("a **b and snake_case_name"))
    }

    @Test
    fun bulletsAndNumbersAreListItems() {
        val blocks = Markdown.parse("- one\n- two\n  - nested\n1. first")
        assertEquals(
            listOf(
                MarkdownBlock.ListItem("•", 0, listOf(MarkdownSpan("one"))),
                MarkdownBlock.ListItem("•", 0, listOf(MarkdownSpan("two"))),
                MarkdownBlock.ListItem("•", 1, listOf(MarkdownSpan("nested"))),
                MarkdownBlock.ListItem("1.", 0, listOf(MarkdownSpan("first"))),
            ),
            blocks,
        )
    }

    @Test
    fun linesOfOneParagraphJoinAndABlankLineSplits() {
        assertEquals(
            listOf(
                MarkdownBlock.Paragraph(listOf(MarkdownSpan("one two"))),
                MarkdownBlock.Paragraph(listOf(MarkdownSpan("three"))),
            ),
            Markdown.parse("one\ntwo\n\nthree"),
        )
    }

    @Test
    fun headingsQuotesRulesAndCodeFences() {
        assertEquals(
            listOf(
                MarkdownBlock.Heading(2, listOf(MarkdownSpan("Title"))),
                MarkdownBlock.Quote(listOf(MarkdownSpan("said"))),
                MarkdownBlock.Rule,
                MarkdownBlock.Code("a\n# not a heading"),
            ),
            Markdown.parse("## Title\n> said\n---\n```\na\n# not a heading\n```"),
        )
    }

    @Test
    fun anUnclosedFenceStillGivesCode() {
        assertEquals(listOf(MarkdownBlock.Code("x")), Markdown.parse("```\nx"))
    }
}
