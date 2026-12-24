package com.lukeneedham.apphub.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lukeneedham.apphub.domain.FeedbackBranchMovedException
import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.domain.FeedbackPlan
import com.lukeneedham.apphub.domain.FeedbackRound
import com.lukeneedham.apphub.domain.FeedbackSender
import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.MissingPermissionException
import com.lukeneedham.apphub.domain.TokenStore
import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Sends the open notes of a PR as feedback items, for the [SendFeedbackButton] that shows them. */
// lint:ignore VM-6: the ViewModel of a component that any page can show, not of a page of its own
class SendFeedbackViewModel(
    private val sender: FeedbackSender,
    tokens: TokenStore,
    private val clock: java.time.Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SendFeedbackUiState(tokenMissing = tokens.token.value == null))
    val uiState: StateFlow<SendFeedbackUiState> = _uiState.asStateFlow()

    private var plan: FeedbackPlan = FeedbackPlan.Blocked("")

    init {
        viewModelScope.launch { tokens.token.collect { token -> _uiState.value = _uiState.value.copy(tokenMissing = token == null) } }
    }

    /** The notes the button was given: whatever is open in them is what the sheet lists. */
    fun setNotes(notes: List<FeedbackNote>) {
        // A round being sent keeps the plan it started with
        if (_uiState.value.isSending) return
        val next = FeedbackRound.plan(notes, clock.instant())
        plan = next
        _uiState.value = when (next) {
            is FeedbackPlan.Blocked -> _uiState.value.copy(items = emptyList(), target = null, fileCount = 0, blocked = next.reason.ifEmpty { null })
            is FeedbackPlan.Ready -> _uiState.value.copy(
                items = next.notes.map { SendFeedbackItem(it.id, summaryOf(it), FeedbackRound.imageNames(it).size) },
                target = if (next.createFrom != null) "${next.repo}, new branch ${next.branch} from ${next.createFrom}" else "${next.repo}, branch ${next.branch}",
                fileCount = FeedbackRound.filePaths(next.branch, next.notes).size,
                blocked = null,
            )
        }
    }

    fun openSheet() {
        _uiState.value = _uiState.value.copy(isSheetOpen = true, error = null)
    }

    fun closeSheet() {
        if (_uiState.value.isSending) return
        _uiState.value = _uiState.value.copy(isSheetOpen = false, error = null)
    }

    /** Commits the items to the branch; on success the sheet closes and [SendFeedbackUiState.launch] opens Claude. A failure leaves every note open. */
    fun send() {
        val ready = plan as? FeedbackPlan.Ready ?: return
        if (!_uiState.value.canSend) return
        _uiState.value = _uiState.value.copy(isSending = true, error = null)
        viewModelScope.launch {
            try {
                val items = sender.send(ready)
                _uiState.value = _uiState.value.copy(
                    isSending = false,
                    isSheetOpen = false,
                    launch = ClaudeLaunch(items.url, items.prompt),
                    // The round is on the branch, so a notes list that could not be updated must not look as if it failed
                    error = null,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not send feedback of ${ready.repo} on ${ready.branch}", e)
                _uiState.value = _uiState.value.copy(isSending = false, error = describe(e))
            }
        }
    }

    /** Claude was opened: forget the launch, so it is not opened again. */
    fun onLaunched() {
        _uiState.value = _uiState.value.copy(launch = null)
    }

    private fun summaryOf(note: FeedbackNote): String {
        val line = note.text.trim().lineSequence().firstOrNull().orEmpty()
        return if (line.length > SUMMARY_LENGTH) line.take(SUMMARY_LENGTH).trimEnd() + "…" else line
    }

    private fun describe(e: Exception): String =
        when (e) {
            is InvalidTokenException -> "GitHub rejected your token. Replace or remove it in Settings."
            is MissingPermissionException -> "Your token cannot write to this repo. In Settings, use a token with Contents: read and write."
            is FeedbackBranchMovedException -> e.message.orEmpty()
            else -> "Could not send the feedback; nothing was committed and the notes are still open. ${e.message.orEmpty()}".trim()
        }

    private companion object {
        const val SUMMARY_LENGTH = 80
    }
}
