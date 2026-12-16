package com.lukeneedham.apphub.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.PullRequestSource
import com.lukeneedham.apphub.domain.RateLimitException
import com.lukeneedham.apphub.domain.WishlistCache
import com.lukeneedham.apphub.domain.WishlistItem
import com.lukeneedham.apphub.domain.WishlistSource
import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The wishlists of all apps on one page, as a single to do list grouped by app. Apps with no items are left out. */
class AllWishlistsViewModel(
    private val apps: PullRequestSource,
    private val wishlists: WishlistSource,
    private val cache: WishlistCache,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AllWishlistsUiState(isLoading = true, apps = appsOf(cache.items.value)))
    val uiState: StateFlow<AllWishlistsUiState> = _uiState.asStateFlow()

    init {
        // Whatever the cache holds is shown at once, and again whenever a page or the preload stores something
        viewModelScope.launch {
            cache.items.collect { items -> _uiState.value = _uiState.value.copy(apps = appsOf(items)) }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                cache.refreshAll(apps, wishlists)
                _uiState.value = _uiState.value.copy(isLoading = false, error = null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not load the wishlists", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = describe(e))
            }
        }
    }

    /** Only the apps that have items. */
    private fun appsOf(items: Map<String, List<WishlistItem>>) =
        items.map { (repo, list) -> AppWishlist(repo, list) }.filter { it.items.isNotEmpty() }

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
