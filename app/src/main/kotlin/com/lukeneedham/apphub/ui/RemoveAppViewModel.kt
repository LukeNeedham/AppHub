package com.lukeneedham.apphub.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.MissingPermissionException
import com.lukeneedham.apphub.domain.RemoveAppSource
import com.lukeneedham.apphub.domain.RepoState
import com.lukeneedham.apphub.domain.TokenStore
import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The page where an app is removed: the user deletes the repo on GitHub, comes back, and this sees that it is gone and offers to clean
 * up `apps.json`. [repo] is `owner/name`. Nothing here deletes anything.
 */
class RemoveAppViewModel(
    private val repo: String,
    private val source: RemoveAppSource,
    private val tokenStore: TokenStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RemoveAppUiState(repo = repo, signedIn = tokenStore.token.value != null))
    val uiState: StateFlow<RemoveAppUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            tokenStore.token.collect { token -> _uiState.update { it.copy(signedIn = token != null) } }
        }
        recheck()
    }

    /** Asks GitHub again whether the repo is there: on opening the page, and each time the user comes back to it. */
    fun recheck() {
        if (_uiState.value.cleanUpStarted) return
        viewModelScope.launch {
            val state = try {
                if (source.repoExists(repo)) RepoState.Exists else RepoState.Gone
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not check whether $repo exists", e)
                RepoState.Unknown
            }
            _uiState.update { it.copy(repoState = state) }
        }
    }

    /** Starts the workflow that removes the app from `apps.json`. Nothing happens unless the repo was seen to be gone. */
    fun cleanUp() {
        val state = _uiState.value
        if (!state.canCleanUp) return
        _uiState.update { it.copy(isStartingCleanUp = true, error = null) }
        viewModelScope.launch {
            try {
                source.cleanUp(state.name)
                _uiState.update { it.copy(isStartingCleanUp = false, cleanUpStarted = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: InvalidTokenException) {
                fail("GitHub rejected your token. Replace or remove it in Settings.")
            } catch (e: MissingPermissionException) {
                fail(
                    "Your token may not start the workflow. It needs the Actions permission (read and write) " +
                        "for the ci-workflows repo: \"All repositories\" covers it.",
                )
            } catch (e: Exception) {
                Logger.e("Could not start the clean up of ${state.name}", e)
                fail(e.message ?: "Could not start the clean up")
            }
        }
    }

    private fun fail(message: String) = _uiState.update { it.copy(isStartingCleanUp = false, error = message) }
}
