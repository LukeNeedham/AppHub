package com.lukeneedham.apphub.ui

/** Mock Markdown for the previews of the composables that draw Markdown. */
internal data class MarkdownMockData(val markdown: String) {
    companion object {
        /** A PR description with the common elements: a paragraph, bullets with bold, code and a link, numbers, a quote and a code block. */
        val description = MarkdownMockData(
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
