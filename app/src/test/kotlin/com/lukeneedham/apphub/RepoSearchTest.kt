package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.matchingRepos
import org.junit.Assert.assertEquals
import org.junit.Test

class RepoSearchTest {
    private val repos = listOf("lukeneedham/AppHub", "lukeneedham/Bar", "lukeneedham/Android-Dock")

    @Test
    fun blankQueryKeepsEveryRepo() {
        assertEquals(repos, matchingRepos(repos, "  "))
    }

    @Test
    fun matchesTheNameIgnoringCase() {
        assertEquals(listOf("lukeneedham/AppHub"), matchingRepos(repos, "apph"))
        assertEquals(listOf("lukeneedham/Bar", "lukeneedham/Android-Dock"), matchingRepos(repos, "R"))
    }

    @Test
    fun theOwnerIsNotSearched() {
        assertEquals(emptyList<String>(), matchingRepos(repos, "luke"))
    }
}
