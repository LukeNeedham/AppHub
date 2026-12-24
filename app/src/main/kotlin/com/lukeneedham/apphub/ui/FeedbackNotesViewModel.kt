package com.lukeneedham.apphub.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lukeneedham.apphub.domain.FeedbackItemChecker
import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.domain.NotesRepository
import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** The notes of every PR and of the main build of one app, [repo] being `owner/name`. */
class FeedbackNotesViewModel(
    repo: String,
    notesRepository: NotesRepository,
    feedbackItems: FeedbackItemChecker,
) : ViewModel() {

    private val notes = FeedbackNotesModel(viewModelScope, repo, prNumber = null, wholeApp = true, repository = notesRepository)

    init {
        // A sent note is done once the PR that fixes it has deleted its directory
        viewModelScope.launch {
            try {
                feedbackItems.checkApp(repo)
            } catch (e: kotlin.coroutines.cancellation.CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not check the feedback items of $repo", e)
            }
        }
    }

    val uiState: StateFlow<FeedbackNotesUiState> = notes.state

    fun setSelected(key: String, selected: Boolean) = notes.setSelected(key, selected)

    fun edit(key: String, text: String) = notes.editText(key, text)

    fun delete(key: String) = notes.delete(key)

    suspend fun readImage(note: FeedbackNote, fileName: String): ByteArray? = notes.readImage(note, fileName)
}
