package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.AppRepoSource
import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.WishlistItem
import com.lukeneedham.apphub.domain.WishlistItemChangedException
import com.lukeneedham.apphub.domain.WishlistItemExistsException
import com.lukeneedham.apphub.domain.WishlistRequest
import com.lukeneedham.apphub.domain.WishlistRequestProcessor
import com.lukeneedham.apphub.domain.WishlistRequestStatus
import com.lukeneedham.apphub.domain.WishlistRequestStore
import com.lukeneedham.apphub.domain.WishlistSource
import com.lukeneedham.apphub.domain.wishlistFileText
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class WishlistRequestProcessorTest {

    private val store = FakeRequestStore()
    private val source = FakeWishlistSource()
    private val apps = FakeAppRepos(setOf("lukeneedham/lyrictutor", "lukeneedham/bar"))
    private val processor = WishlistRequestProcessor(store, source, apps)

    private fun request(
        id: String = "r1",
        repo: String = "LukeNeedham/LyricTutor",
        title: String = "Pink back button",
        text: String = "Show the back button in pink.",
    ) = WishlistRequest(id = id, repo = repo, title = title, text = text, createdAt = 1L).also { store.requests[id] = it }

    @Test
    fun addsTheItemAndMarksTheRequestAdded() = runTest {
        request()
        assertEquals(0, processor.processPending())
        assertEquals(listOf(Triple("LukeNeedham/LyricTutor", "Pink back button", "Show the back button in pink.")), source.added)
        assertEquals(WishlistRequestStatus.Added, store.requests.getValue("r1").status)
        assertEquals("pink-back-button.md", store.requests.getValue("r1").fileName)
    }

    @Test
    fun theRepoIsMatchedWithoutRegardToCase() = runTest {
        request(repo = "lukeneedham/BAR")
        processor.processPending()
        assertEquals(WishlistRequestStatus.Added, store.requests.getValue("r1").status)
    }

    @Test
    fun aRepoThatIsNotAnAppFailsAndNothingIsCommitted() = runTest {
        request(repo = "someone/else")
        assertEquals(0, processor.processPending())
        assertEquals(WishlistRequestStatus.Failed, store.requests.getValue("r1").status)
        assertTrue(store.requests.getValue("r1").error.orEmpty().contains("not an app"))
        assertTrue(source.added.isEmpty())
    }

    @Test
    fun aTitleWithNoLettersFails() = runTest {
        request(title = "!!!")
        assertEquals(0, processor.processPending())
        assertEquals(WishlistRequestStatus.Failed, store.requests.getValue("r1").status)
        assertTrue(source.added.isEmpty())
    }

    @Test
    fun aFileThatExistsWithTheSameTextIsAddedNotFailed() = runTest {
        val r = request()
        source.existing["pink-back-button.md"] = wishlistFileText(r.title, r.text)
        assertEquals(0, processor.processPending())
        assertEquals(WishlistRequestStatus.Added, store.requests.getValue("r1").status)
        assertEquals("pink-back-button.md", store.requests.getValue("r1").fileName)
    }

    @Test
    fun aFileThatExistsWithAnotherTextFails() = runTest {
        request()
        source.existing["pink-back-button.md"] = "# Pink back button\n\nSomething else.\n"
        assertEquals(0, processor.processPending())
        assertEquals(WishlistRequestStatus.Failed, store.requests.getValue("r1").status)
        assertNull(store.requests.getValue("r1").fileName)
    }

    @Test
    fun aLostConnectionKeepsTheRequestPendingWithTheReason() = runTest {
        request()
        source.failure = IOException("Unable to resolve host")
        assertEquals(1, processor.processPending())
        val stored = store.requests.getValue("r1")
        assertEquals(WishlistRequestStatus.Pending, stored.status)
        assertEquals("Unable to resolve host", stored.error)
    }

    @Test
    fun aRejectedTokenKeepsTheRequestPendingSoItGoesThroughOnceTheTokenIsFixed() = runTest {
        request()
        source.failure = InvalidTokenException()
        assertEquals(1, processor.processPending())
        assertEquals(WishlistRequestStatus.Pending, store.requests.getValue("r1").status)
        source.failure = null
        assertEquals(0, processor.processPending())
        assertEquals(WishlistRequestStatus.Added, store.requests.getValue("r1").status)
    }

    @Test
    fun aFailedLookUpOfTheAppsLeavesEveryRequestPending() = runTest {
        request("r1")
        request("r2", title = "Second")
        apps.failure = IOException("offline")
        assertEquals(2, processor.processPending())
        assertEquals(setOf("offline"), store.requests.values.map { it.error }.toSet())
        assertTrue(source.added.isEmpty())
    }

    @Test
    fun oneBadRequestDoesNotStopTheOthers() = runTest {
        request("r1", repo = "someone/else")
        request("r2", title = "Second")
        assertEquals(0, processor.processPending())
        assertEquals(WishlistRequestStatus.Failed, store.requests.getValue("r1").status)
        assertEquals(WishlistRequestStatus.Added, store.requests.getValue("r2").status)
    }

    @Test
    fun settledRequestsAreNotTriedAgain() = runTest {
        request()
        processor.processPending()
        processor.processPending()
        assertEquals(1, source.added.size)
    }

    @Test
    fun anUnknownStatusWordIsPending() {
        assertEquals(WishlistRequestStatus.Pending, WishlistRequestStatus.of("something-new"))
        assertEquals(WishlistRequestStatus.Pending, WishlistRequestStatus.of(null))
        assertEquals(WishlistRequestStatus.Added, WishlistRequestStatus.of("added"))
        assertEquals(WishlistRequestStatus.Failed, WishlistRequestStatus.of("failed"))
    }
}

private class FakeRequestStore : WishlistRequestStore {
    val requests = linkedMapOf<String, WishlistRequest>()

    override suspend fun pending() = requests.values.filter { it.status == WishlistRequestStatus.Pending }.sortedBy { it.createdAt }

    override suspend fun setAdded(id: String, fileName: String) {
        requests[id] = requests.getValue(id).copy(status = WishlistRequestStatus.Added, fileName = fileName, error = null)
    }

    override suspend fun setFailed(id: String, error: String) {
        requests[id] = requests.getValue(id).copy(status = WishlistRequestStatus.Failed, error = error)
    }

    override suspend fun setWaiting(id: String, error: String) {
        requests[id] = requests.getValue(id).copy(error = error)
    }
}

private class FakeAppRepos(private val repos: Set<String>) : AppRepoSource {
    var failure: Exception? = null
    override suspend fun repos(): Set<String> = failure?.let { throw it } ?: repos
}

private class FakeWishlistSource : WishlistSource {
    val added = mutableListOf<Triple<String, String, String>>()

    /** File name to text of the files that are in the repo already. */
    val existing = mutableMapOf<String, String>()
    var failure: Exception? = null

    override suspend fun items(repo: String): List<WishlistItem> = existing.keys.map { WishlistItem(it) }

    override suspend fun add(repo: String, title: String, description: String): WishlistItem {
        failure?.let { throw it }
        val fileName = com.lukeneedham.apphub.domain.wishlistFileName(title) ?: throw IllegalArgumentException("The title needs letters or digits")
        if (fileName in existing) throw WishlistItemExistsException(fileName)
        added += Triple(repo, title, description)
        return WishlistItem(fileName)
    }

    override suspend fun read(repo: String, item: WishlistItem): String = existing.getValue(item.fileName)
    override suspend fun update(repo: String, item: WishlistItem, text: String) = throw WishlistItemChangedException(item.fileName)
    override suspend fun delete(repo: String, item: WishlistItem) = throw WishlistItemChangedException(item.fileName)
}
