package com.lukeneedham.apphub.domain

/** The repos (`owner/name`) whose name contains [query], ignoring case and surrounding spaces; all of them for a blank query. */
fun matchingRepos(repos: List<String>, query: String): List<String> {
    val needle = query.trim()
    if (needle.isEmpty()) return repos
    return repos.filter { it.substringAfter('/').contains(needle, ignoreCase = true) }
}
