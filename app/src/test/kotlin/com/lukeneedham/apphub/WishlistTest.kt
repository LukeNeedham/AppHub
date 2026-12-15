package com.lukeneedham.apphub

import com.lukeneedham.apphub.data.CommentDto
import com.lukeneedham.apphub.data.ContentEntryDto
import com.lukeneedham.apphub.data.FileExistsException
import com.lukeneedham.apphub.data.GithubApi
import com.lukeneedham.apphub.data.IssueDto
import com.lukeneedham.apphub.data.ReleaseDto
import com.lukeneedham.apphub.data.WishlistRepository
import com.lukeneedham.apphub.domain.RateLimitInfo
import com.lukeneedham.apphub.domain.WishlistItem
import com.lukeneedham.apphub.domain.MissingPermissionException
import com.lukeneedham.apphub.domain.WishlistItemExistsException
import com.lukeneedham.apphub.domain.WishlistSource
import com.lukeneedham.apphub.domain.wishlistFileName
import com.lukeneedham.apphub.domain.wishlistFileText
import com.lukeneedham.apphub.domain.claudeSessionUrl
import com.lukeneedham.apphub.domain.isWishlistItem
import com.lukeneedham.apphub.domain.wishlistPrompt
import com.lukeneedham.apphub.ui.WishlistViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WishlistTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeApi(private val entries: List<ContentEntryDto>) : GithubApi {
        val created = mutableListOf<Triple<String, String, String>>()
        var existing = false
        override suspend fun createFile(repo: String, path: String, content: String, message: String) {
            if (existing) throw FileExistsException(path)
            created += Triple(repo, path, content)
        }
        override suspend fun wishlist(repo: String) = entries
        override suspend fun openPullRequests(): List<IssueDto> = emptyList()
        override suspend fun repositories(): List<String> = emptyList()
        override suspend fun commonApps(): Set<String> = emptySet()
        override suspend fun comments(repo: String, number: Int): List<CommentDto> = emptyList()
        override suspend fun mainRelease(repo: String): ReleaseDto? = null
        override suspend fun releasePublishedAt(repo: String, tag: String): String? = null
        override suspend fun checkToken(token: String) = RateLimitInfo(5000, 5000)
    }

    @Test
    fun `an item is a markdown file that is not a readme`() {
        assertTrue(isWishlistItem("dark-mode.md"))
        assertFalse(isWishlistItem(".gitkeep"))
        assertFalse(isWishlistItem("README.md"))
        assertFalse(isWishlistItem("notes.txt"))
    }

    @Test
    fun `the title of an item is its file name as words`() {
        assertEquals("Dark mode", WishlistItem("dark-mode.md").title)
        assertEquals("Offline quiz", WishlistItem("offline_quiz.md").title)
    }

    @Test
    fun `the prompt names the item and tells Claude to remove it when the work is implemented`() {
        val prompt = wishlistPrompt("LukeNeedham/FlagTutor", WishlistItem("dark-mode.md"))

        assertTrue(prompt.contains("dark-mode.md"))
        assertTrue(prompt.contains("LukeNeedham/FlagTutor"))
        assertTrue(prompt.contains("remove wishlist/dark-mode.md from the repo"))
    }

    @Test
    fun `the link carries the repo and the prompt, encoded`() {
        val url = claudeSessionUrl("o/r", "a b&c")

        assertEquals("https://claude.ai/code?repo=o%2Fr&prompt=a%20b%26c", url)
    }

    @Test
    fun `the repository lists only the markdown files, in name order`() = runTest {
        val api = FakeApi(
            listOf(
                ContentEntryDto("b-item.md", "file"),
                ContentEntryDto(".gitkeep", "file"),
                ContentEntryDto("a-item.md", "file"),
                ContentEntryDto("sub.md", "dir"),
            ),
        )

        assertEquals(listOf(WishlistItem("a-item.md"), WishlistItem("b-item.md")), WishlistRepository(api).items("o/r"))
    }

    @Test
    fun `the view model shows the items, and an error when they cannot be read`() = runTest {
        val ok = object : WishlistSource {
            override suspend fun items(repo: String) = listOf(WishlistItem("a.md"))
            override suspend fun add(repo: String, title: String, description: String) = WishlistItem("new.md")
        }
        val viewModel = WishlistViewModel("o/r", ok)
        advanceUntilIdle()
        assertEquals(listOf(WishlistItem("a.md")), viewModel.uiState.value.items)
        assertFalse(viewModel.uiState.value.isLoading)

        val failing = object : WishlistSource {
            override suspend fun items(repo: String): List<WishlistItem> = throw java.io.IOException("offline")
            override suspend fun add(repo: String, title: String, description: String): WishlistItem = throw java.io.IOException("offline")
        }
        val failed = WishlistViewModel("o/r", failing)
        advanceUntilIdle()
        assertNotNull(failed.uiState.value.error)
        assertFalse(failed.uiState.value.isLoading)
    }

    @Test
    fun `the file name of an item is its title as lower case words`() {
        assertEquals("dark-mode.md", wishlistFileName("Dark mode!"))
        assertEquals("a-b-c.md", wishlistFileName("  A / B -- C "))
        assertEquals(null, wishlistFileName("!!!"))
    }

    @Test
    fun `the file of an item has its title as heading and then the description`() {
        assertEquals("# Dark mode\n\nFollow the system.\n", wishlistFileText("Dark mode", " Follow the system. "))
        assertEquals("# Dark mode\n", wishlistFileText("Dark mode", ""))
    }

    @Test
    fun `adding an item creates its file in the wishlist directory`() = runTest {
        val api = FakeApi(emptyList())

        val item = WishlistRepository(api).add("o/r", "Dark mode", "Follow the system.")

        assertEquals(WishlistItem("dark-mode.md"), item)
        assertEquals(listOf(Triple("o/r", "wishlist/dark-mode.md", "# Dark mode\n\nFollow the system.\n")), api.created)
    }

    @Test
    fun `adding an item that is there already says so`() = runTest {
        val api = FakeApi(emptyList()).also { it.existing = true }

        try {
            WishlistRepository(api).add("o/r", "Dark mode", "")
            org.junit.Assert.fail("expected an exception")
        } catch (e: WishlistItemExistsException) {
            assertEquals("dark-mode.md", e.fileName)
        }
    }

    @Test
    fun `saving a draft adds the item to the list and closes the form, and a refused token keeps the form open with a message`() = runTest {
        val added = mutableListOf<String>()
        var refuse = false
        val source = object : WishlistSource {
            override suspend fun items(repo: String) = listOf(WishlistItem("a.md"))
            override suspend fun add(repo: String, title: String, description: String): WishlistItem {
                if (refuse) throw MissingPermissionException()
                added += title
                return WishlistItem("b.md")
            }
        }
        val viewModel = WishlistViewModel("o/r", source)
        advanceUntilIdle()

        viewModel.startDraft()
        viewModel.onTitleChange("B")
        viewModel.save()
        advanceUntilIdle()
        assertEquals(listOf("B"), added)
        assertEquals(listOf(WishlistItem("a.md"), WishlistItem("b.md")), viewModel.uiState.value.items)
        assertEquals(null, viewModel.uiState.value.draft)

        refuse = true
        viewModel.startDraft()
        viewModel.onTitleChange("C")
        viewModel.save()
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.draft?.error)
        assertFalse(viewModel.uiState.value.draft!!.isSaving)
    }
}
