package com.lukeneedham.apphub.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.MissingPermissionException
import com.lukeneedham.apphub.domain.RateLimitException
import com.lukeneedham.apphub.domain.WishlistItemExistsException
import com.lukeneedham.apphub.domain.WishlistSource
import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The wishlist of one app, [repo] being `owner/name`. */
class WishlistViewModel(
    private val repo: String,
    private val source: WishlistSource,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WishlistUiState())
    val uiState: StateFlow<WishlistUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                _uiState.value = _uiState.value.copy(isLoading = false, error = null, items = source.items(repo))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not load the wishlist of $repo", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = describe(e))
            }
        }
    }

    fun startDraft() {
        _uiState.value = _uiState.value.copy(draft = WishlistDraft())
    }

    fun cancelDraft() {
        _uiState.value = _uiState.value.copy(draft = null)
    }

    fun onTitleChange(title: String) = updateDraft { it.copy(title = title, error = null) }

    fun onDescriptionChange(description: String) = updateDraft { it.copy(description = description, error = null) }

    /** Writes the draft to the repo as a new item, and closes the form when it is there. */
    fun save() {
        val draft = _uiState.value.draft ?: return
        if (!draft.canSave) return
        updateDraft { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                val item = source.add(repo, draft.title, draft.description)
                val items = (_uiState.value.items + item).distinctBy { it.fileName }.sortedBy { it.fileName.lowercase() }
                _uiState.value = _uiState.value.copy(items = items, draft = null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not add a wishlist item to $repo", e)
                updateDraft { it.copy(isSaving = false, error = describeSave(e)) }
            }
        }
    }

    private fun updateDraft(change: (WishlistDraft) -> WishlistDraft) {
        val draft = _uiState.value.draft ?: return
        _uiState.value = _uiState.value.copy(draft = change(draft))
    }

    private fun describeSave(e: Exception): String =
        when (e) {
            is InvalidTokenException -> "GitHub rejected your token. Replace or remove it in Settings."
            is MissingPermissionException -> "Your token cannot write to this repo. In Settings, use a token with Contents: read and write."
            is WishlistItemExistsException -> "There is already an item named ${e.fileName}. Pick another title."
            else -> e.message ?: "Could not add the item"
        }

    private fun describe(e: Exception): String =
        when (e) {
            is RateLimitException -> "GitHub's rate limit for anonymous requests is used up."
            is InvalidTokenException -> "GitHub rejected your token. Replace or remove it in Settings."
            else -> e.message ?: "Could not load the wishlist"
        }
}
