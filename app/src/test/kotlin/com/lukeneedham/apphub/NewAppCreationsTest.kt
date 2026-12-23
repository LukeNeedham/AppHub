package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.MissingPermissionException
import com.lukeneedham.apphub.domain.NewAppCreations
import com.lukeneedham.apphub.domain.NewAppException
import com.lukeneedham.apphub.domain.NewAppProgress
import com.lukeneedham.apphub.domain.NewAppSource
import com.lukeneedham.apphub.domain.NewAppStack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class NewAppCreationsTest {

    private val dispatcher = StandardTestDispatcher()

    private class FakeSource(private val behaviour: (Boolean) -> Flow<NewAppProgress>) : NewAppSource {
        val repoExistsCalls = mutableListOf<Boolean>()
        override fun create(name: String, stack: NewAppStack, isPrivate: Boolean, repoExists: Boolean): Flow<NewAppProgress> {
            repoExistsCalls += repoExists
            return behaviour(repoExists)
        }
    }

    private val done = NewAppProgress.Done("LukeNeedham/LyricTutor", "run-url")

    private fun creations(source: NewAppSource) = NewAppCreations(source, CoroutineScope(dispatcher))

    @Test
    fun `a creation is listed at once and follows the progress to the end`() = runTest(dispatcher) {
        val creations = creations(FakeSource { flowOf(NewAppProgress.Starting, NewAppProgress.Running("run-url"), done) })

        creations.start("LyricTutor", NewAppStack.Kmp, isPrivate = false)
        assertEquals(NewAppProgress.CreatingRepo, creations.all.value.single().progress)
        advanceUntilIdle()

        val creation = creations.all.value.single()
        assertEquals(done, creation.progress)
        assertEquals("LukeNeedham/LyricTutor", creation.repo)
        assertTrue(creation.isDone)
        assertFalse(creation.isFailed)
    }

    @Test
    fun `a creation that is running is not started twice`() = runTest(dispatcher) {
        val source = FakeSource { flow { emit(NewAppProgress.Waiting); awaitCancellation() } }
        val creations = creations(source)
        creations.start("LyricTutor", NewAppStack.Kmp, false)
        advanceUntilIdle()

        creations.start("lyrictutor", NewAppStack.NextJs, false)
        advanceUntilIdle()

        assertEquals(1, source.repoExistsCalls.size)
        assertEquals(1, creations.all.value.size)
        assertEquals(NewAppStack.Kmp, creations.all.value.single().stack)
    }

    @Test
    fun `a failure stays, with its message`() = runTest(dispatcher) {
        val message = "A repository named LyricTutor exists already, or GitHub does not take the name."
        val creations = creations(FakeSource { flow { throw NewAppException(message) } })

        creations.start("LyricTutor", NewAppStack.Kmp, false)
        advanceUntilIdle()

        val creation = creations.all.value.single()
        assertEquals(message, creation.error)
        assertTrue(creation.isFailed)
        assertFalse(creation.repoExists)
    }

    @Test
    fun `a rejected token, a missing permission and any other failure each get a message`() = runTest(dispatcher) {
        val errors = listOf<Exception>(InvalidTokenException(), MissingPermissionException(), IOException("GitHub returned 422")).map { failure ->
            val creations = creations(FakeSource { flow { throw failure } })
            creations.start("LyricTutor", NewAppStack.Kmp, false)
            advanceUntilIdle()
            creations.all.value.single().error!!
        }
        assertTrue(errors[0].contains("rejected"))
        assertTrue(errors[1].contains("Actions"))
        assertEquals("GitHub returned 422", errors[2])
    }

    @Test
    fun `trying again after the repo was made only starts its setup again`() = runTest(dispatcher) {
        val source = FakeSource { repoExists ->
            if (repoExists) flowOf(NewAppProgress.Starting, done) else flow { emit(NewAppProgress.Starting); throw IOException("no") }
        }
        val creations = creations(source)
        creations.start("LyricTutor", NewAppStack.Kmp, false)
        advanceUntilIdle()
        assertTrue(creations.all.value.single().isFailed)
        assertTrue(creations.all.value.single().repoExists)

        creations.retry("LyricTutor")
        assertNull(creations.all.value.single().error)
        advanceUntilIdle()

        assertEquals(listOf(false, true), source.repoExistsCalls)
        assertTrue(creations.all.value.single().isDone)
    }

    @Test
    fun `trying again after the repo could not be made makes it`() = runTest(dispatcher) {
        val source = FakeSource { repoExists -> if (repoExists) flowOf(done) else flow { throw IOException("no") } }
        val creations = creations(source)
        creations.start("LyricTutor", NewAppStack.Kmp, false)
        advanceUntilIdle()

        creations.retry("LyricTutor")
        advanceUntilIdle()

        assertEquals(listOf(false, false), source.repoExistsCalls)
    }

    @Test
    fun `a run that ended without success can be tried again`() = runTest(dispatcher) {
        val source = FakeSource { repoExists -> if (repoExists) flowOf(done) else flowOf(NewAppProgress.Failed("run-url")) }
        val creations = creations(source)
        creations.start("LyricTutor", NewAppStack.Kmp, false)
        advanceUntilIdle()
        assertTrue(creations.all.value.single().isFailed)

        creations.retry("LyricTutor")
        advanceUntilIdle()

        assertTrue(creations.all.value.single().isDone)
    }
}
