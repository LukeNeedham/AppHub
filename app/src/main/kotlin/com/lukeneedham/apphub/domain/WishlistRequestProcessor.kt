package com.lukeneedham.apphub.domain

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Commits the wishlist requests of the apps. A request is `added` when its item is in the repo, `failed` when it can never be (the repo is not an app,
 * the title has no letters or digits, another item has that file name), and otherwise stays `pending` with the reason, because the cause (no signal,
 * a missing token) can go away. Retrying a request is safe: a file that exists with the very text of the request counts as added.
 */
class WishlistRequestProcessor(
    private val store: WishlistRequestStore,
    private val source: WishlistSource,
    private val apps: AppRepoSource,
) : PendingProcessor {
    private val lock = Mutex()

    override suspend fun processPending(): Int = lock.withLock {
        val pending = store.pending()
        if (pending.isEmpty()) return 0
        val known = try {
            apps.repos()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            pending.forEach { store.setWaiting(it.id, reasonOf(e)) }
            return pending.size
        }
        pending.count { !process(it, known) }
    }

    /** True when the request is settled (added or failed). */
    private suspend fun process(request: WishlistRequest, known: Set<String>): Boolean {
        if (request.repo.lowercase() !in known) {
            store.setFailed(request.id, "${request.repo} is not an app of ci-workflows")
            return true
        }
        val fileName = wishlistFileName(request.title)
        if (fileName == null) {
            store.setFailed(request.id, "The title needs letters or digits")
            return true
        }
        return try {
            try {
                source.add(request.repo, request.title, request.text)
                store.setAdded(request.id, fileName)
            } catch (e: WishlistItemExistsException) {
                settleExisting(request, fileName)
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            store.setWaiting(request.id, reasonOf(e))
            false
        }
    }

    /** The file is there already: this very request that was committed before its answer was stored, or another item. */
    private suspend fun settleExisting(request: WishlistRequest, fileName: String) {
        val existing = source.read(request.repo, WishlistItem(fileName))
        if (existing == wishlistFileText(request.title, request.text)) {
            store.setAdded(request.id, fileName)
        } else {
            store.setFailed(request.id, "The wishlist already has a different item named $fileName")
        }
    }

    private fun reasonOf(e: Exception): String = e.message ?: e::class.simpleName ?: "Failed"
}
