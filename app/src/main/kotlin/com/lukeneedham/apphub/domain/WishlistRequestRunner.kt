package com.lukeneedham.apphub.domain

import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Runs [processor] in the background whenever [start] is called (a request came in, or AppHub started) and, while requests still wait, tries again
 * after each of [retryDelaysMillis]; a new request wakes it at once. When the delays are used up it rests until the next [start].
 */
class WishlistRequestRunner(
    private val processor: PendingProcessor,
    private val scope: CoroutineScope,
    private val retryDelaysMillis: List<Long> = defaultRetryDelaysMillis,
) {
    private val triggers = Channel<Unit>(Channel.CONFLATED)
    private var worker: Job? = null

    @Synchronized
    fun start() {
        if (worker == null) worker = scope.launch { for (trigger in triggers) drain() }
        triggers.trySend(Unit)
    }

    private suspend fun drain() {
        var attempt = 0
        while (true) {
            if (processOnce() == 0) return
            val wait = retryDelaysMillis.getOrNull(attempt++) ?: return
            if (withTimeoutOrNull(wait) { triggers.receive() } != null) attempt = 0
        }
    }

    /** The number still pending; one that could not even be read counts as pending, so it is tried again. */
    private suspend fun processOnce(): Int = try {
        processor.processPending()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Logger.e("Could not process the wishlist requests", e)
        1
    }

    companion object {
        /** 15 seconds, then doubling up to about 16 minutes. */
        val defaultRetryDelaysMillis: List<Long> = List(7) { 15_000L shl it }
    }
}
