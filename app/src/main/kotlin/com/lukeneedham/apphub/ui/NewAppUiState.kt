package com.lukeneedham.apphub.ui

import com.lukeneedham.apphub.domain.NewAppStack
import com.lukeneedham.apphub.domain.newAppNameError

/** The form that starts a project. Once it is started the form is blank again: the progress is on the page of that project. */
data class NewAppUiState(
    /** Whether there is a GitHub token (Settings): without one the workflow cannot be started. */
    val signedIn: Boolean = false,
    /** Whether the token that creates repos is saved (in Settings). */
    val hasCreationToken: Boolean = false,
    val name: String = "",
    /** What the project is built with. Null until the user chooses: there is no default, so nothing can be created without one. */
    val stack: NewAppStack? = null,
    val isPrivate: Boolean = false,
) {
    /** What is wrong with [name]; nothing is said before anything was typed. */
    val nameError: String? get() = if (name.isEmpty()) null else newAppNameError(name)

    val canCreate: Boolean
        get() = signedIn && hasCreationToken && name.isNotEmpty() && nameError == null && stack != null
}
