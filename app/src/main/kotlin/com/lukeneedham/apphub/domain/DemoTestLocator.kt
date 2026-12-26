package com.lukeneedham.apphub.domain

/** Finds the source of a UI test from its name `Class.method` (what a demo says it was recorded by) among the files of a branch. */
object DemoTestLocator {
    /** The path of the file of the test class: `Class.kt`, the one in an instrumented source set before any other; null when there is none. */
    fun pathOf(paths: List<String>, test: String): String? {
        val file = "${test.substringBefore('.')}.kt"
        val candidates = paths.filter { it == file || it.endsWith("/$file") }
        return instrumentedMarkers.firstNotNullOfOrNull { marker -> candidates.firstOrNull { marker in it } } ?: candidates.firstOrNull()
    }

    /** The 1-based line of `fun method` in [source]; null when it is not there. */
    fun lineOf(source: String, test: String): Int? {
        val method = test.substringAfter('.', "").takeIf { it.isNotEmpty() } ?: return null
        val declaration = Regex("""\bfun\s+`?${Regex.escape(method)}`?\s*\(""")
        val index = source.lineSequence().indexOfFirst { declaration.containsMatchIn(it) }
        return if (index < 0) null else index + 1
    }

    /** The page of [path] on [branch] of [repo] (`owner/name`) on GitHub, at [line] when it is known. */
    fun urlOf(repo: String, branch: String, path: String, line: Int?): String =
        "https://github.com/$repo/blob/$branch/$path" + (line?.let { "#L$it" } ?: "")

    /** Where to land when the test cannot be found: the branch itself. */
    fun branchUrl(repo: String, branch: String): String = "https://github.com/$repo/tree/$branch"

    private val instrumentedMarkers = listOf("androidInstrumentedTest", "androidTest")
}
