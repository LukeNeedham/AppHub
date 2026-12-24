package com.lukeneedham.apphub.ui

import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.domain.FeedbackStatus
import com.lukeneedham.apphub.domain.NotesRepository
import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The state and the actions of a list of feedback notes, shared by the ViewModels that show one (the PR page and the notes page of an app). It is a plain
 * class, not a ViewModel: the ViewModel that owns it gives it its `viewModelScope`. With [prNumber] null and [wholeApp] false it is the main build.
 * Every open note is ticked until the tester unticks it.
 */
class FeedbackNotesModel(
    private val scope: CoroutineScope,
    private val repo: String,
    private val prNumber: Int?,
    private val wholeApp: Boolean,
    private val repository: NotesRepository,
) {
    private val _state = MutableStateFlow(FeedbackNotesUiState())
    val state: StateFlow<FeedbackNotesUiState> = _state.asStateFlow()

    // Touched on the main thread only
    private var notes: List<FeedbackNote> = emptyList()
    private val unticked = mutableSetOf<String>()

    init {
        scope.launch {
            val flow = if (wholeApp) repository.notesOfApp(repo) else repository.notes(repo, prNumber)
            flow.collect {
                notes = it
                publish()
            }
        }
    }

    /** Ticks or unticks a note for the next round. A note that is not open cannot be ticked: it stays out of the selection. */
    fun setSelected(key: String, selected: Boolean) {
        if (selected) unticked.remove(key) else unticked.add(key)
        publish()
    }

    fun editText(key: String, text: String) = launchOn(key) { repository.updateText(repo, it.prNumber, it.id, text) }

    fun delete(key: String) = launchOn(key) { repository.delete(repo, it.prNumber, it.id) }

    /** The image of [fileName] of a note, for its thumbnail. */
    suspend fun readImage(note: FeedbackNote, fileName: String): ByteArray? =
        try {
            repository.readImage(repo, note.prNumber, note.id, fileName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.e("Could not read $fileName of note ${note.id}", e)
            null
        }

    private fun launchOn(key: String, action: suspend (FeedbackNote) -> Unit) {
        val note = notes.firstOrNull { keyOf(it) == key } ?: return
        scope.launch {
            try {
                action(note)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not change note ${note.id}", e)
            }
        }
    }

    private fun publish() {
        // A note that is gone is forgotten, so an id that comes back (a new note after a delete) starts ticked
        unticked.retainAll(notes.map { keyOf(it) }.toSet())
        _state.value = FeedbackNotesUiState(
            notes.sortedByDescending { it.createdAt }.map { FeedbackNoteItem(it, selected = it.status == FeedbackStatus.Open && keyOf(it) !in unticked) },
        )
    }

    companion object {
        fun keyOf(note: FeedbackNote): String = "${note.prNumber ?: "main"}/${note.id}"
    }
}
