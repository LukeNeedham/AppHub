package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.PendingProcessor
import com.lukeneedham.apphub.domain.WishlistRequestRunner
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class WishlistRequestRunnerTest {

    /** Answers with the next number of [stillPending], then with the last one again; [calls] counts the runs. */
    private class FakeProcessor(private val stillPending: List<Int>) : PendingProcessor {
        var calls = 0
        override suspend fun processPending(): Int = stillPending[minOf(calls++, stillPending.lastIndex)]
    }

    @Test
    fun startsOnceAndRestsWhenNothingIsPending() = runTest {
        val processor = FakeProcessor(listOf(0))
        val runner = WishlistRequestRunner(processor, backgroundScope, listOf(100, 200))
        runner.start()
        runCurrent()
        advanceTimeBy(10_000)
        assertEquals(1, processor.calls)
    }

    @Test
    fun triesAgainAfterEachDelayUntilNothingIsPending() = runTest {
        val processor = FakeProcessor(listOf(1, 1, 0))
        val runner = WishlistRequestRunner(processor, backgroundScope, listOf(100, 200))
        runner.start()
        runCurrent()
        assertEquals(1, processor.calls)
        advanceTimeBy(101)
        assertEquals(2, processor.calls)
        advanceTimeBy(201)
        assertEquals(3, processor.calls)
        advanceTimeBy(10_000)
        assertEquals(3, processor.calls)
    }

    @Test
    fun givesUpWhenTheDelaysAreUsedUpAndRestartsOnTheNextStart() = runTest {
        val processor = FakeProcessor(listOf(1))
        val runner = WishlistRequestRunner(processor, backgroundScope, listOf(100, 200))
        runner.start()
        advanceTimeBy(10_000)
        assertEquals(3, processor.calls)
        runner.start()
        runCurrent()
        assertEquals(4, processor.calls)
    }

    @Test
    fun aNewRequestWakesItAtOnceInsteadOfWaitingForTheDelay() = runTest {
        val processor = FakeProcessor(listOf(1))
        val runner = WishlistRequestRunner(processor, backgroundScope, listOf(1_000))
        runner.start()
        runCurrent()
        assertEquals(1, processor.calls)
        advanceTimeBy(50)
        runner.start()
        runCurrent()
        assertEquals(2, processor.calls)
    }

    @Test
    fun aFailingProcessorIsTriedAgainAndNeverKillsTheRunner() = runTest {
        var calls = 0
        val processor = PendingProcessor {
            calls++
            if (calls == 1) throw IOException("database is locked") else 0
        }
        val runner = WishlistRequestRunner(processor, backgroundScope, listOf(100))
        runner.start()
        runCurrent()
        advanceTimeBy(101)
        assertEquals(2, calls)
    }
}
