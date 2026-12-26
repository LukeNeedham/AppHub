package com.lukeneedham.apphub.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lukeneedham.apphub.domain.CiStatus
import com.lukeneedham.apphub.domain.CiStatusSource
import com.lukeneedham.apphub.domain.DemoTestSource
import com.lukeneedham.apphub.domain.FeedbackItemChecker
import com.lukeneedham.apphub.domain.InstallTracker
import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.MergeRefusedException
import com.lukeneedham.apphub.domain.MergeSource
import com.lukeneedham.apphub.domain.MissingPermissionException
import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.domain.NotesRepository
import com.lukeneedham.apphub.domain.PullRequest
import com.lukeneedham.apphub.domain.PullRequestDemos
import com.lukeneedham.apphub.domain.PullRequestSource
import com.lukeneedham.apphub.domain.PullRequestState
import com.lukeneedham.apphub.domain.RateLimitException
import com.lukeneedham.apphub.domain.TestProgress
import com.lukeneedham.apphub.domain.statusFor
import com.lukeneedham.apphub.domain.testStepItems
import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** The page of one pull request, [repo] being `owner/name`. */
class PullRequestViewModel(
    private val repo: String,
    private val number: Int,
    private val source: PullRequestSource,
    private val downloads: ApkDownloads,
    private val tracker: InstallTracker,
    private val merger: MergeSource,
    private val ciSource: CiStatusSource,
    private val progress: TestProgress,
    notesRepository: NotesRepository,
    private val feedbackItems: FeedbackItemChecker,
    private val demoTests: DemoTestSource,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PullRequestUiState())
    val uiState: StateFlow<PullRequestUiState> = _uiState.asStateFlow()

    // All of this is touched on the main thread only, from viewModelScope
    private var pullRequest: PullRequest? = source.cached().firstOrNull { it.repo == repo && it.number == number }
    private var isLoading = true
    private var error: String? = null
    private var notFound = false
    private var isMerging = false
    private var mergeError: String? = null
    private var merged = false
    private var ci: CiStatus = CiStatus.Checking
    private var ciJob: Job? = null
    private val notes = FeedbackNotesModel(viewModelScope, repo, number, wholeApp = false, repository = notesRepository)

    init {
        // The saved pull request is on the page from the first frame, while the list loads
        publish()
        refresh()
        viewModelScope.launch { downloads.changes.drop(1).collect { publish() } }
        viewModelScope.launch { notes.state.collect { publish() } }
    }

    fun refresh() {
        viewModelScope.launch {
            isLoading = true
            publish()
            try {
                // A merged or closed PR is not in the open list: look it up, so its page stays available
                val found = source.openPullRequests().firstOrNull { it.repo == repo && it.number == number }
                    ?: source.find(repo, number)
                pullRequest = found
                notFound = found == null
                error = null
                if (found != null && !merged && found.state == PullRequestState.Open) watchCi()
                if (found != null) checkFeedbackItems()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not load $repo#$number", e)
                error = describe(e)
            }
            isLoading = false
            publish()
        }
    }

    /** Call whenever the app comes back to the foreground: an install may have finished. */
    fun onResume() {
        tracker.confirmPending()
        // CI may have pushed a commit of its own meanwhile
        if (pullRequest?.state == PullRequestState.Open && !merged) watchCi()
        publish()
    }

    /** Reads the CI status, and again every [CI_POLL_MS] while it runs. */
    private fun watchCi() {
        ciJob?.cancel()
        ciJob = viewModelScope.launch {
            while (true) {
                try {
                    ci = ciSource.status(repo, number)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Logger.e("Could not read the CI status of $repo#$number", e)
                    ci = CiStatus.Unknown(e.message)
                }
                publish()
                if (ci !is CiStatus.Running) break
                delay(CI_POLL_MS)
            }
        }
    }

    /** Marks the feedback items of this PR whose directory is gone from the branch as done; a failure only shows in the log. */
    private suspend fun checkFeedbackItems() {
        try {
            feedbackItems.check(repo, number)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.e("Could not check the feedback items of $repo#$number", e)
        }
    }

    /** Squash merges the pull request and remembers it as merged: nothing is loaded from GitHub again. */
    fun merge() {
        if (isMerging || merged) return
        isMerging = true
        mergeError = null
        publish()
        viewModelScope.launch {
            try {
                merger.merge(repo, number)
                merged = true
                pullRequest = pullRequest?.copy(state = PullRequestState.Merged)
                ciJob?.cancel()
                isMerging = false
                // Home and the lists of the apps drop it too
                source.markMerged(repo, number)
                publish()
                return@launch
            } catch (e: CancellationException) {
                throw e
            } catch (e: InvalidTokenException) {
                mergeError = "GitHub rejected your token. Replace or remove it in Settings."
            } catch (e: MissingPermissionException) {
                mergeError = "Your token cannot merge here. In Settings, use a token with Pull requests: read and write on this repo."
            } catch (e: MergeRefusedException) {
                mergeError = e.message
            } catch (e: Exception) {
                Logger.e("Could not merge $repo#$number", e)
                mergeError = e.message ?: "Could not merge the pull request"
            }
            isMerging = false
            publish()
        }
    }

    fun download() {
        pullRequest?.let(downloads::download)
    }

    fun cancelDownload() {
        pullRequest?.let { downloads.cancel(it.key) }
    }

    fun install() {
        pullRequest?.let(downloads::install)
    }

    /** Ticks or unticks [step], one of the testing steps of the PR: remembered by its exact text. */
    fun setStepDone(step: String, done: Boolean) {
        val pr = pullRequest ?: return
        if (step !in pr.testSteps) return
        progress.setDone(repo, number, step, done)
        publish()
    }

    /** Ticks or unticks a feedback note for the next round. */
    fun setNoteSelected(key: String, selected: Boolean) = notes.setSelected(key, selected)

    fun editNote(key: String, text: String) = notes.editText(key, text)

    fun deleteNote(key: String) = notes.delete(key)

    suspend fun readNoteImage(note: FeedbackNote, fileName: String): ByteArray? = notes.readImage(note, fileName)

    /** The GitHub page of the UI test [test] of a demo, as it is on the branch of this PR; the PR itself when its branch is not known. */
    suspend fun demoTestUrl(test: String): String {
        val pr = pullRequest ?: return ""
        val branch = pr.branch ?: return pr.url
        return demoTests.urlOf(repo, branch, test)
    }

    fun open() {
        pullRequest?.let(downloads::open)
    }

    private fun publish() {
        val pr = pullRequest
        _uiState.value = PullRequestUiState(
            isLoading = isLoading,
            error = error,
            item = pr?.let { PullRequestItem(it, downloads.stateOf(it), tracker.statusFor(it.offer)) },
            notFound = notFound,
            isMerging = isMerging,
            mergeError = mergeError,
            merged = merged || pr?.state == PullRequestState.Merged,
            closed = pr?.state == PullRequestState.Closed,
            ci = ci,
            feedbackNotes = notes.state.value,
            demos = pr?.demos ?: PullRequestDemos.none,
            testSteps = pr?.let { testStepItems(it.testSteps, progress.doneSteps(repo, number)) }.orEmpty(),
        )
    }

    private fun describe(e: Exception): String =
        when (e) {
            is RateLimitException -> "GitHub's rate limit for anonymous requests is used up. Try again later."
            is InvalidTokenException -> "GitHub rejected your token. Replace or remove it in Settings."
            else -> e.message ?: "Could not load the pull request"
        }

    private companion object {
        const val CI_POLL_MS = 15_000L
    }
}
