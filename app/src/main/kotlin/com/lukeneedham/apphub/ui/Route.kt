package com.lukeneedham.apphub.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The destinations of the app, one per page: [Home] is `HomePage`, and so on. */
@Serializable
sealed interface Route : NavKey {
    @Serializable
    data object Home : Route

    /** The page of one app, by its repo `owner/name`: all its pull requests and its main build. */
    @Serializable
    data class App(val repo: String) : Route

    /**
     * The page of one pull request. [repo] is `owner/name`. [openedAt] is set when opened from a deep link, so opening
     * the same pull request again is a new entry, which reloads.
     */
    @Serializable
    data class PullRequest(val repo: String, val number: Int, val openedAt: Long = 0) : Route

    /** The wishlist of one app, by its repo `owner/name`: the Markdown files of its `wishlist/` directory. */
    @Serializable
    data class Wishlist(val repo: String) : Route

    /** Where an app is deleted and removed from `apps.json`, by its repo `owner/name`. */
    @Serializable
    data class RemoveApp(val repo: String) : Route

    @Serializable
    data object Settings : Route

    @Serializable
    data object NewApp : Route

    @Serializable
    data object Debug : Route

    @Serializable
    data object Logs : Route

    @Serializable
    data object Crashes : Route

    @Serializable
    data object Network : Route
}
