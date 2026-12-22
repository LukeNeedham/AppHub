package com.lukeneedham.apphub.ui

import com.lukeneedham.apphub.domain.NewAppCreation

data class NewAppProgressUiState(
    val name: String,
    /** Null when no project of that name is being created: after a restart of the app, which forgets them. */
    val creation: NewAppCreation? = null,
)
