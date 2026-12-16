package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.PullRequest
import com.lukeneedham.apphub.domain.PullRequestSource
import com.lukeneedham.apphub.domain.WishlistCache
import com.lukeneedham.apphub.domain.WishlistItem
import com.lukeneedham.apphub.domain.WishlistSource
import com.lukeneedham.apphub.ui.WishlistViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WishlistCacheTest {
    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class Source(val items: Map<String, List<WishlistItem>>, val failing: Set<String> = emptySet()) : WishlistSource {
        override suspend fun items(repo: String): List<WishlistItem> =
            if (repo in failing) throw java.io.IOException("offline") else items[repo].orEmpty()
        override suspend fun add(repo: String, title: String, description: String) = WishlistItem("new.md")
        override suspend fun read(repo: String, item: WishlistItem) = ""
        override suspend fun update(repo: String, item: WishlistItem, text: String) {}
        override suspend fun delete(repo: String, item: WishlistItem) {}
    }

    private class Apps(val repos: List<String>) : PullRequestSource {
        override suspend fun openPullRequests(): List<PullRequest> = emptyList()
        override suspend fun repositories() = repos
    }

    @Test
    fun `refreshAll stores the wishlist of every app, and an app that fails keeps what it had`() = runTest {
        val cache = WishlistCache()
        val apps = Apps(listOf("o/a", "o/b"))
        cache.refreshAll(apps, Source(mapOf("o/a" to listOf(WishlistItem("x.md")), "o/b" to listOf(WishlistItem("y.md")))))
        assertEquals(listOf(WishlistItem("x.md")), cache.get("o/a"))
        assertEquals(listOf(WishlistItem("y.md")), cache.get("o/b"))

        cache.refreshAll(apps, Source(emptyMap(), failing = setOf("o/b")))
        assertEquals(emptyList<WishlistItem>(), cache.get("o/a"))
        assertEquals(listOf(WishlistItem("y.md")), cache.get("o/b"))
        assertNull(cache.get("o/c"))
    }

    @Test
    fun `the wishlist page starts from the cache`() = runTest {
        val cache = WishlistCache()
        cache.put("o/r", listOf(WishlistItem("cached.md")))
        val viewModel = WishlistViewModel("o/r", Source(emptyMap()), cache)
        assertEquals(listOf(WishlistItem("cached.md")), viewModel.uiState.value.items)
    }
}
