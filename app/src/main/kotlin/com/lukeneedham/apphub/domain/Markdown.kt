package com.lukeneedham.apphub.domain

/** A piece of text inside a Markdown block, with the inline styles that apply to all of it. */
data class MarkdownSpan(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val code: Boolean = false,
    /** The target when the span is a link. */
    val link: String? = null,
)

/** A block of a Markdown text, as drawn on the PR page. Only what PR descriptions use: headings, paragraphs, lists, quotes, code and rules. */
sealed interface MarkdownBlock {
    data class Heading(val level: Int, val spans: List<MarkdownSpan>) : MarkdownBlock

    data class Paragraph(val spans: List<MarkdownSpan>) : MarkdownBlock

    /** [marker] is `•` for a bullet, or the number with its dot (`1.`) for a numbered item. [depth] is 0 for a top-level item. */
    data class ListItem(val marker: String, val depth: Int, val spans: List<MarkdownSpan>) : MarkdownBlock

    data class Quote(val spans: List<MarkdownSpan>) : MarkdownBlock

    data class Code(val text: String) : MarkdownBlock

    data object Rule : MarkdownBlock
}

/** A small, forgiving Markdown parser: it never throws, and anything it does not know is shown as plain text. */
object Markdown {
    private val headingLine = Regex("^\\s{0,3}(#{1,6})\\s+(.*?)\\s*#*\\s*$")
    private val ruleLine = Regex("^\\s{0,3}([-*_])(\\s*\\1){2,}\\s*$")
    private val listLine = Regex("^(\\s*)([-*+]|\\d+[.)])\\s+(.*)$")
    private val quoteLine = Regex("^\\s{0,3}>\\s?(.*)$")
    private val fenceLine = Regex("^\\s{0,3}(```|~~~).*$")

    fun parse(markdown: String): List<MarkdownBlock> {
        val blocks = mutableListOf<MarkdownBlock>()
        // What is being collected across lines: a paragraph, a quote or a list item, as text not yet parsed for inline styles
        var kind: String? = null
        var text = StringBuilder()
        var marker = ""
        var depth = 0
        val code = mutableListOf<String>()
        var inCode = false

        fun append(line: String) {
            if (text.isNotEmpty()) text.append(' ')
            text.append(line.trim())
        }

        fun flush() {
            val raw = text.toString()
            when (kind) {
                "paragraph" -> blocks += MarkdownBlock.Paragraph(parseInline(raw))
                "quote" -> blocks += MarkdownBlock.Quote(parseInline(raw))
                "list" -> blocks += MarkdownBlock.ListItem(marker, depth, parseInline(raw))
            }
            kind = null
            text = StringBuilder()
        }

        for (line in markdown.replace("\r\n", "\n").replace('\r', '\n').split('\n')) {
            if (inCode) {
                if (fenceLine.matches(line)) {
                    blocks += MarkdownBlock.Code(code.joinToString("\n"))
                    code.clear()
                    inCode = false
                } else {
                    code += line
                }
                continue
            }
            if (fenceLine.matches(line)) {
                flush()
                inCode = true
                continue
            }
            if (line.isBlank()) {
                flush()
                continue
            }
            val heading = headingLine.matchEntire(line)
            if (heading != null) {
                flush()
                blocks += MarkdownBlock.Heading(heading.groupValues[1].length, parseInline(heading.groupValues[2]))
                continue
            }
            if (ruleLine.matches(line)) {
                flush()
                blocks += MarkdownBlock.Rule
                continue
            }
            val item = listLine.matchEntire(line)
            if (item != null) {
                flush()
                kind = "list"
                depth = item.groupValues[1].replace("\t", "    ").length / 2
                val bullet = item.groupValues[2]
                marker = if (bullet[0].isDigit()) bullet else "•"
                append(item.groupValues[3])
                continue
            }
            val quote = quoteLine.matchEntire(line)
            if (quote != null) {
                if (kind != "quote") flush()
                kind = "quote"
                append(quote.groupValues[1])
                continue
            }
            // A plain line continues the paragraph, quote or list item before it
            if (kind == null) kind = "paragraph"
            append(line)
        }
        if (inCode) blocks += MarkdownBlock.Code(code.joinToString("\n"))
        flush()
        return blocks
    }

    /** Bold, italic, `code` and links; the rest is plain. An unclosed marker is plain text. */
    fun parseInline(text: String): List<MarkdownSpan> = merge(inline(text, bold = false, italic = false))

    private fun inline(text: String, bold: Boolean, italic: Boolean): List<MarkdownSpan> {
        val spans = mutableListOf<MarkdownSpan>()
        val plain = StringBuilder()

        fun flushPlain() {
            if (plain.isNotEmpty()) {
                spans += MarkdownSpan(plain.toString(), bold = bold, italic = italic)
                plain.clear()
            }
        }

        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (c == '\\' && i + 1 < text.length && !text[i + 1].isLetterOrDigit() && !text[i + 1].isWhitespace()) {
                plain.append(text[i + 1])
                i += 2
                continue
            }
            if (c == '`') {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    flushPlain()
                    spans += MarkdownSpan(text.substring(i + 1, end), bold = bold, italic = italic, code = true)
                    i = end + 1
                    continue
                }
            }
            if (c == '[') {
                val link = linkAt(text, i)
                if (link != null) {
                    flushPlain()
                    inline(link.label, bold, italic).forEach { spans += it.copy(link = link.target) }
                    i = link.end
                    continue
                }
            }
            if ((c == '*' || c == '_') && i + 1 < text.length && text[i + 1] == c) {
                val end = closing(text, "$c$c", i + 2)
                if (end != null) {
                    flushPlain()
                    spans += inline(text.substring(i + 2, end), bold = true, italic = italic)
                    i = end + 2
                    continue
                }
            }
            if (c == '*' || c == '_') {
                val intraWord = c == '_' && i > 0 && text[i - 1].isLetterOrDigit()
                val end = if (intraWord) null else closing(text, c.toString(), i + 1)
                if (end != null) {
                    flushPlain()
                    spans += inline(text.substring(i + 1, end), bold = bold, italic = true)
                    i = end + 1
                    continue
                }
            }
            plain.append(c)
            i++
        }
        flushPlain()
        return spans
    }

    private class LinkMatch(val label: String, val target: String, val end: Int)

    private fun linkAt(text: String, start: Int): LinkMatch? {
        val labelEnd = text.indexOf("](", start + 1)
        if (labelEnd < 0) return null
        val targetEnd = text.indexOf(')', labelEnd + 2)
        if (targetEnd < 0) return null
        val label = text.substring(start + 1, labelEnd)
        val target = text.substring(labelEnd + 2, targetEnd).trim().substringBefore(' ')
        if (label.isEmpty() || target.isEmpty()) return null
        return LinkMatch(label, target, targetEnd + 1)
    }

    /** The index of the [marker] that closes an emphasis opened before [from], or null. The text between must not start or end with a space. */
    private fun closing(text: String, marker: String, from: Int): Int? {
        if (from >= text.length || text[from].isWhitespace()) return null
        var i = from
        while (i < text.length) {
            if (text[i] == '`') {
                val end = text.indexOf('`', i + 1)
                if (end < 0) return null
                i = end + 1
                continue
            }
            if (text.startsWith(marker, i) && i > from && !text[i - 1].isWhitespace()) {
                // A single marker must not be half of a double one
                val doubled = marker.length == 1 && i + 1 < text.length && text[i + 1] == marker[0]
                if (!doubled) return i
                i += 2
                continue
            }
            i++
        }
        return null
    }

    private fun merge(spans: List<MarkdownSpan>): List<MarkdownSpan> {
        val merged = mutableListOf<MarkdownSpan>()
        for (span in spans) {
            val last = merged.lastOrNull()
            if (last != null && last.copy(text = "") == span.copy(text = "")) {
                merged[merged.lastIndex] = last.copy(text = last.text + span.text)
            } else {
                merged += span
            }
        }
        return merged
    }
}
