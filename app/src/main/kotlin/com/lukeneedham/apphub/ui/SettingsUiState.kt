package com.lukeneedham.apphub.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lukeneedham.apphub.data.GithubApi
import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.RateLimitInfo
import com.lukeneedham.apphub.domain.TokenStore
import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val signedIn: Boolean = false,
    val showAutoMergePrs: Boolean = false,
    /** Whether AppHub may draw over other apps, which lets it open its screens from the background. */
    val canOpenFromBackground: Boolean = false,
    val input: String = "",
    val isChecking: Boolean = false,
    val error: String? = null,
    val rateLimit: RateLimitInfo? = null,
    /** Whether the token that creates repos (the New app page) is saved. */
    val hasRepoCreationToken: Boolean = false,
    /** What was typed for that token, until it is saved. */
    val repoCreationTokenInput: String = "",
)
