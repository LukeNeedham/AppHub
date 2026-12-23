package com.lukeneedham.apphub.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lukeneedham.apphub.domain.NewAppCreations
import com.lukeneedham.apphub.domain.NewAppStack
import com.lukeneedham.apphub.domain.TokenStore
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The form of a new project. [create] hands the project to [creations], which carries it out whatever page is open, and the page of
 * that project opens. [tokenStore] is the token of Settings, which starts the workflow; [repoCreationTokenStore] holds a token of its
 * own, which only creates the repo, so that no secret of the common repo can. Both are entered in Settings: this page only reads them.
 */
class NewAppViewModel(
    private val creations: NewAppCreations,
    private val tokenStore: TokenStore,
    private val repoCreationTokenStore: TokenStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        NewAppUiState(
            signedIn = tokenStore.token.value != null,
            hasCreationToken = repoCreationTokenStore.token.value != null,
        ),
    )
    val uiState: StateFlow<NewAppUiState> = _uiState.asStateFlow()

    private val createdEvents = Channel<String>(Channel.BUFFERED)

    /** The name of each project that was started, once: the page of its progress opens. */
    val created: Flow<String> = createdEvents.receiveAsFlow()

    init {
        viewModelScope.launch {
            tokenStore.token.collect { token -> _uiState.update { it.copy(signedIn = token != null) } }
        }
        viewModelScope.launch {
            repoCreationTokenStore.token.collect { token -> _uiState.update { it.copy(hasCreationToken = token != null) } }
        }
    }

    fun onNameChange(name: String) {
        _uiState.update { it.copy(name = name) }
    }

    fun onStackChange(stack: NewAppStack) {
        _uiState.update { it.copy(stack = stack) }
    }

    fun onPrivateChange(isPrivate: Boolean) {
        _uiState.update { it.copy(isPrivate = isPrivate) }
    }

    /** Starts the project and clears the form. Nothing happens while the name is wrong, no stack is chosen or a token is missing. */
    fun create() {
        val state = _uiState.value
        val stack = state.stack
        if (!state.canCreate || stack == null) return
        creations.start(state.name, stack, state.isPrivate)
        _uiState.update { NewAppUiState(signedIn = it.signedIn, hasCreationToken = it.hasCreationToken) }
        createdEvents.trySend(state.name)
    }
}
