package com.lukeneedham.apphub.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.MissingPermissionException
import com.lukeneedham.apphub.domain.RateLimitException
import com.lukeneedham.apphub.domain.WishlistCache
import com.lukeneedham.apphub.domain.WishlistItem
import com.lukeneedham.apphub.domain.WishlistItemChangedException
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
    /** What every page last loaded; this page starts from it and writes its changes back. */
    private val cache: WishlistCache = WishlistCache(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(WishlistUiState(items = cache.get(repo).orEmpty()))
    val uiState: StateFlow<WishlistUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val items = source.items(repo)
                cache.put(repo, items)
                _uiState.value = _uiState.value.copy(isLoading = false, error = null, items = items)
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
                cache.put(repo, items)
                _uiState.value = _uiState.value.copy(items = items, draft = null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not add a wishlist item to $repo", e)
                updateDraft { it.copy(isSaving = false, error = describeSave(e)) }
            }
        }
    }

    /** Opens or closes [item]; its text is read when it is opened for the first time. */
    fun toggle(item: WishlistItem) {
        val state = _uiState.value
        if (item.fileName in state.expanded) {
            _uiState.value = state.copy(expanded = state.expanded - item.fileName)
            return
        }
        _uiState.value = state.copy(expanded = state.expanded + item.fileName)
        if (item.fileName !in state.texts) read(item)
    }

    private fun read(item: WishlistItem) {
        _uiState.value = _uiState.value.let { it.copy(reading = it.reading + item.fileName, readErrors = it.readErrors - item.fileName) }
        viewModelScope.launch {
            try {
                val text = source.read(repo, item)
                _uiState.value = _uiState.value.let { it.copy(reading = it.reading - item.fileName, texts = it.texts + (item.fileName to text)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not read ${item.fileName} of $repo", e)
                _uiState.value = _uiState.value.let {
                    it.copy(reading = it.reading - item.fileName, readErrors = it.readErrors + (item.fileName to (e.message ?: "Could not read the item")))
                }
            }
        }
    }

    fun startEdit(item: WishlistItem) {
        val text = _uiState.value.texts[item.fileName] ?: return
        _uiState.value = _uiState.value.copy(edit = WishlistEdit(item.fileName, text))
    }

    fun cancelEdit() {
        _uiState.value = _uiState.value.copy(edit = null)
    }

    fun onEditTextChange(text: String) = updateEdit { it.copy(text = text, error = null) }

    /** Writes the edited text to the repo, and closes the editor when it is there. */
    fun saveEdit() {
        val edit = _uiState.value.edit ?: return
        if (!edit.canSave) return
        updateEdit { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                source.update(repo, WishlistItem(edit.fileName), edit.text)
                _uiState.value = _uiState.value.let { it.copy(texts = it.texts + (edit.fileName to edit.text), edit = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not update ${edit.fileName} of $repo", e)
                updateEdit { it.copy(isSaving = false, error = describeSave(e)) }
            }
        }
    }

    fun askDelete(item: WishlistItem) {
        _uiState.value = _uiState.value.copy(deleting = WishlistDelete(item.fileName))
    }

    fun cancelDelete() {
        _uiState.value = _uiState.value.copy(deleting = null)
    }

    /** Deletes the item being confirmed from the repo, and closes the dialog when it is gone. */
    fun confirmDelete() {
        val deleting = _uiState.value.deleting ?: return
        if (deleting.isDeleting) return
        _uiState.value = _uiState.value.copy(deleting = deleting.copy(isDeleting = true, error = null))
        viewModelScope.launch {
            try {
                source.delete(repo, WishlistItem(deleting.fileName))
                cache.put(repo, _uiState.value.items.filter { it.fileName != deleting.fileName })
                _uiState.value = _uiState.value.let {
                    it.copy(
                        items = it.items.filter { item -> item.fileName != deleting.fileName },
                        expanded = it.expanded - deleting.fileName,
                        texts = it.texts - deleting.fileName,
                        deleting = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not delete ${deleting.fileName} of $repo", e)
                _uiState.value = _uiState.value.copy(deleting = deleting.copy(isDeleting = false, error = describeSave(e)))
            }
        }
    }

    private fun updateEdit(change: (WishlistEdit) -> WishlistEdit) {
        val edit = _uiState.value.edit ?: return
        _uiState.value = _uiState.value.copy(edit = change(edit))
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
            is WishlistItemChangedException -> "${e.fileName} was changed in the repo meanwhile. Cancel, refresh and edit it again."
            else -> e.message ?: "Could not save the item"
        }

    private fun describe(e: Exception): String =
        when (e) {
            is RateLimitException -> "GitHub's rate limit for anonymous requests is used up."
            is InvalidTokenException -> "GitHub rejected your token. Replace or remove it in Settings."
            else -> e.message ?: "Could not load the wishlist"
        }
}
