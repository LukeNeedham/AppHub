package com.lukeneedham.apphub.domain

import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * The wishlist items of every app, in memory only. It is filled in the background when the app starts, so the wishlist pages
 * have something to show at once and then refresh on top of it. The pages write what they load and change back into it.
 */
class WishlistCache {
    private val _items = MutableStateFlow<Map<String, List<WishlistItem>>>(emptyMap())

    /** The items by repo (`owner/name`), in the order the apps were first stored. A repo is missing until it has been loaded. */
    val items: StateFlow<Map<String, List<WishlistItem>>> = _items.asStateFlow()

    fun get(repo: String): List<WishlistItem>? = _items.value[repo]

    fun put(repo: String, items: List<WishlistItem>) {
        _items.value = _items.value + (repo to items)
    }

    /**
     * Loads the wishlist of every app and stores it. An app that fails keeps what it had. Throws only when the list of apps
     * cannot be loaded.
     */
    suspend fun refreshAll(apps: PullRequestSource, wishlists: WishlistSource) {
        val repos = (apps.openPullRequests().map { it.repo } + apps.repositories()).distinct()
        val limit = Semaphore(4)
        coroutineScope {
            repos.map { repo ->
                async {
                    try {
                        put(repo, limit.withPermit { wishlists.items(repo) })
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Logger.e("Could not load the wishlist of $repo", e)
                    }
                }
            }.awaitAll()
        }
    }
}
