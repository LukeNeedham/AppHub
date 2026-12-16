package com.lukeneedham.apphub.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.PullRequestSource
import com.lukeneedham.apphub.domain.RateLimitException
import com.lukeneedham.apphub.domain.WishlistItem
import com.lukeneedham.apphub.domain.WishlistSource
import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** The wishlists of all apps on one page, as a single to do list grouped by app. Apps with no items are left out. */
class AllWishlistsViewModel(
    private val apps: PullRequestSource,
    private val wishlists: WishlistSource,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AllWishlistsUiState())
    val uiState: StateFlow<AllWishlistsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val repos = (apps.openPullRequests().map { it.repo } + apps.repositories()).distinct()
                val limit = Semaphore(4)
                val loaded = coroutineScope {
                    repos.map { repo ->
                        async {
                            try {
                                AppWishlist(repo, limit.withPermit { wishlists.items(repo) })
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                // One app that fails must not hide the others
                                Logger.e("Could not load the wishlist of $repo", e)
                                AppWishlist(repo, emptyList())
                            }
                        }
                    }.awaitAll()
                }
                _uiState.value = _uiState.value.copy(isLoading = false, error = null, apps = loaded.filter { it.items.isNotEmpty() })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not load the wishlists", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = describe(e))
            }
        }
    }

    /** Opens or closes [item] of [repo]; its text is read when it is opened for the first time. */
    fun toggle(repo: String, item: WishlistItem) {
        val key = wishlistKey(repo, item)
        val state = _uiState.value
        if (key in state.expanded) {
            _uiState.value = state.copy(expanded = state.expanded - key)
            return
        }
        _uiState.value = state.copy(expanded = state.expanded + key)
        if (key in state.texts) return
        viewModelScope.launch {
            try {
                val text = wishlists.read(repo, item)
                _uiState.value = _uiState.value.let { it.copy(texts = it.texts + (key to text)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not read ${item.fileName} of $repo", e)
                _uiState.value = _uiState.value.let { it.copy(texts = it.texts + (key to "Could not read the item")) }
            }
        }
    }

    private fun describe(e: Exception): String =
        when (e) {
            is RateLimitException -> "GitHub's rate limit for anonymous requests is used up."
            is InvalidTokenException -> "GitHub rejected your token. Replace or remove it in Settings."
            else -> e.message ?: "Could not load the wishlists"
        }
}
