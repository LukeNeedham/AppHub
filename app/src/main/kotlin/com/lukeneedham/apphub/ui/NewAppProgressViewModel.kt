package com.lukeneedham.apphub.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lukeneedham.apphub.domain.NewAppCreations
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** The progress of the creation of the project [name], which [creations] carries out. */
class NewAppProgressViewModel(
    private val name: String,
    private val creations: NewAppCreations,
) : ViewModel() {

    val uiState: StateFlow<NewAppProgressUiState> = creations.all
        .map { NewAppProgressUiState(name, creations.find(name)) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, NewAppProgressUiState(name, creations.find(name)))

    fun retry() = creations.retry(name)
}
