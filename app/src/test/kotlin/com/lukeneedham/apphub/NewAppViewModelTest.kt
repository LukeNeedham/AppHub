package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.NewAppCreations
import com.lukeneedham.apphub.domain.NewAppProgress
import com.lukeneedham.apphub.domain.NewAppStack
import com.lukeneedham.apphub.domain.NewAppSource
import com.lukeneedham.apphub.domain.TokenStore
import com.lukeneedham.apphub.ui.NewAppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NewAppViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeSource(private val behaviour: (String, Boolean) -> Flow<NewAppProgress>) : NewAppSource {
        val started = mutableListOf<Pair<String, Boolean>>()
        val stacks = mutableListOf<NewAppStack>()

        override fun create(name: String, stack: NewAppStack, isPrivate: Boolean, repoExists: Boolean): Flow<NewAppProgress> {
            started += name to isPrivate
            stacks += stack
            return behaviour(name, isPrivate)
        }
    }

    private class MemoryTokens(initial: String? = "github_pat_x") : TokenStore {
        private val state = MutableStateFlow(initial)
        override val token: StateFlow<String?> = state
        override fun set(token: String?) { state.value = token }
    }

    private val done = NewAppProgress.Done("LukeNeedham/LyricTutor", "run-url")

    private fun viewModel(
        source: FakeSource,
        tokens: TokenStore = MemoryTokens(),
        creationTokens: TokenStore = MemoryTokens("github_pat_create"),
    ) = NewAppViewModel(NewAppCreations(source, CoroutineScope(dispatcher)), tokens, creationTokens)

    @Test
    fun `without a token nothing can be created`() = runTest(dispatcher) {
        val source = FakeSource { _, _ -> flowOf(done) }
        val viewModel = viewModel(source, MemoryTokens(null))
        viewModel.onNameChange("LyricTutor")
        viewModel.onStackChange(NewAppStack.Kmp)

        viewModel.create()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.signedIn)
        assertTrue(source.started.isEmpty())
    }

    @Test
    fun `without a repo creation token nothing can be created`() = runTest(dispatcher) {
        val source = FakeSource { _, _ -> flowOf(done) }
        val viewModel = viewModel(source, creationTokens = MemoryTokens(null))
        viewModel.onNameChange("LyricTutor")
        viewModel.onStackChange(NewAppStack.Kmp)

        viewModel.create()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.hasCreationToken)
        assertFalse(viewModel.uiState.value.canCreate)
        assertTrue(source.started.isEmpty())
    }

    @Test
    fun `a repo creation token saved in Settings while the page is open enables it`() = runTest(dispatcher) {
        val creationTokens = MemoryTokens(null)
        val viewModel = viewModel(FakeSource { _, _ -> flowOf(done) }, creationTokens = creationTokens)
        viewModel.onNameChange("LyricTutor")
        viewModel.onStackChange(NewAppStack.Kmp)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.canCreate)

        creationTokens.set("github_pat_new")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.hasCreationToken)
        assertTrue(viewModel.uiState.value.canCreate)
    }

    @Test
    fun `a repo creation token removed in Settings stops creating`() = runTest(dispatcher) {
        val creationTokens = MemoryTokens("github_pat_create")
        val viewModel = viewModel(FakeSource { _, _ -> flowOf(done) }, creationTokens = creationTokens)
        viewModel.onNameChange("LyricTutor")
        viewModel.onStackChange(NewAppStack.Kmp)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.canCreate)

        creationTokens.set(null)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.hasCreationToken)
        assertFalse(viewModel.uiState.value.canCreate)
    }

    @Test
    fun `a token that arrives later enables it`() = runTest(dispatcher) {
        val tokens = MemoryTokens(null)
        val viewModel = viewModel(FakeSource { _, _ -> flowOf(done) }, tokens)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.signedIn)

        tokens.set("github_pat_x")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.signedIn)
    }

    @Test
    fun `a wrong name says what is wrong and cannot be created`() = runTest(dispatcher) {
        val source = FakeSource { _, _ -> flowOf(done) }
        val viewModel = viewModel(source)

        viewModel.onNameChange("my app")
        viewModel.create()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.nameError)
        assertFalse(viewModel.uiState.value.canCreate)
        assertTrue(source.started.isEmpty())
    }

    @Test
    fun `nothing is said about the name before anything is typed`() = runTest(dispatcher) {
        assertNull(viewModel(FakeSource { _, _ -> flowOf(done) }).uiState.value.nameError)
    }

    @Test
    fun `the app is created with the name and the visibility asked for, the form clears and the page of the project opens`() = runTest(dispatcher) {
        val source = FakeSource { _, _ -> flowOf(NewAppProgress.CreatingRepo, NewAppProgress.Starting, done) }
        val viewModel = viewModel(source)
        viewModel.onNameChange("LyricTutor")
        viewModel.onStackChange(NewAppStack.Kmp)
        viewModel.onPrivateChange(true)

        viewModel.create()
        advanceUntilIdle()

        assertEquals(listOf("LyricTutor" to true), source.started)
        assertEquals("LyricTutor", viewModel.created.first())
        val state = viewModel.uiState.value
        assertEquals("", state.name)
        assertNull(state.stack)
        assertTrue("the saved tokens stay", state.signedIn && state.hasCreationToken)
    }

    @Test
    fun `there is no default stack, so nothing can be created until one is chosen`() = runTest(dispatcher) {
        val source = FakeSource { _, _ -> flowOf(done) }
        val viewModel = viewModel(source)
        viewModel.onNameChange("LyricTutor")

        assertNull(viewModel.uiState.value.stack)
        assertFalse(viewModel.uiState.value.canCreate)
        viewModel.create()
        advanceUntilIdle()
        assertTrue(source.started.isEmpty())

        viewModel.onStackChange(NewAppStack.NextJs)
        assertTrue(viewModel.uiState.value.canCreate)
    }

    @Test
    fun `the chosen stack is what is created`() = runTest(dispatcher) {
        val source = FakeSource { _, _ -> flowOf(done) }
        val viewModel = viewModel(source)
        viewModel.onNameChange("MySite")
        viewModel.onStackChange(NewAppStack.Kmp)
        viewModel.onStackChange(NewAppStack.NextJs)

        viewModel.create()
        advanceUntilIdle()

        assertEquals(listOf(NewAppStack.NextJs), source.stacks)
    }
}
