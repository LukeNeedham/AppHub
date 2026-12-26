package com.lukeneedham.apphub.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lukeneedham.apphub.domain.CiStatus
import com.lukeneedham.apphub.domain.InstallTracker
import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.PullRequest
import com.lukeneedham.apphub.domain.PullRequestDemos
import com.lukeneedham.apphub.domain.PullRequestSource
import com.lukeneedham.apphub.domain.RateLimitException
import com.lukeneedham.apphub.domain.TestStepItem
import com.lukeneedham.apphub.domain.statusFor
import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

data class PullRequestUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    /** Null until the PR is found: in the saved list, or the freshly loaded one. */
    val item: PullRequestItem? = null,
    /** The list loaded and has no such PR: it was merged or closed, or never existed. */
    val notFound: Boolean = false,
    /** The CI of the head commit: the merge button shows only once it passed. */
    val ci: CiStatus = CiStatus.Checking,
    /** The merge is in progress. */
    val isMerging: Boolean = false,
    /** Why the last merge did not happen. */
    val mergeError: String? = null,
    /** The PR was merged from this page. */
    val merged: Boolean = false,
    /** The PR was closed without being merged. */
    val closed: Boolean = false,
    /** The testing steps of the PR, each with whether the tester ticked it. */
    val testSteps: List<TestStepItem> = emptyList(),
    /** The demo videos CI recorded for this PR; none for a PR without. */
    val demos: PullRequestDemos = PullRequestDemos.none,
    /** The feedback notes of this PR, with which are ticked for the next round. */
    val feedbackNotes: FeedbackNotesUiState = FeedbackNotesUiState(),
)
