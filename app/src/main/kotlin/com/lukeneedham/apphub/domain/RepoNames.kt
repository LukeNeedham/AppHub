package com.lukeneedham.apphub.domain

/** What a repo name from an app has to look like before AppHub uses it: `owner/name`, with only letters, digits, `.`, `_` and `-`, and nothing that starts with a dot. */
object RepoNames {
    private val pattern = Regex("[A-Za-z0-9_-][A-Za-z0-9_.-]*/[A-Za-z0-9_-][A-Za-z0-9_.-]*")

    fun isValid(repo: String): Boolean = pattern.matches(repo)
}
