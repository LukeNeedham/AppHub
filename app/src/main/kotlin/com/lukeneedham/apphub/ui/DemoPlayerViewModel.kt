package com.lukeneedham.apphub.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lukeneedham.apphub.domain.PullRequestSource
import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The full screen page of one demo clip: the [index]th demo of PR [number] of [repo] (`owner/name`). */
class DemoPlayerViewModel(
    private val repo: String,
    private val number: Int,
    private val index: Int,
    private val source: PullRequestSource,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        // The page was opened from the PR page, which has the PR in the saved list: the clip is there from the first frame
        DemoPlayerUiState(clip = source.cached().firstOrNull { it.repo == repo && it.number == number }?.demos?.clips?.getOrNull(index)),
    )
    val uiState: StateFlow<DemoPlayerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val clip = try {
                val pr = source.openPullRequests().firstOrNull { it.repo == repo && it.number == number } ?: source.find(repo, number)
                pr?.demos?.clips?.getOrNull(index)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.w("Could not load the demo $index of $repo#$number", e)
                null
            }
            // A clip that is already on the page stays, even if the PR lost its demos meanwhile
            _uiState.value = if (clip != null) DemoPlayerUiState(clip = clip) else _uiState.value.let { it.copy(missing = it.clip == null) }
        }
    }
}
