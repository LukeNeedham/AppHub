package com.lukeneedham.apphub.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The destinations of the app, one per page: [Home] is `HomePage`, and so on. */
@Serializable
sealed interface Route : NavKey {
    /**
     * The one page of the apps: a pager with one page per app, under the row of their icons. [repo] is the app to
     * show first (`owner/name`), set when opened from a link. [openedAt] is set with it, so every link is a new entry
     * with a fresh state, even when the same app was opened by a link before.
     */
    @Serializable
    data class Home(val repo: String? = null, val openedAt: Long = 0) : Route

    /**
     * The page of one pull request. [repo] is `owner/name`. [openedAt] is set when opened from a deep link, so opening
     * the same pull request again is a new entry, which reloads.
     */
    @Serializable
    data class PullRequest(val repo: String, val number: Int, val openedAt: Long = 0) : Route

    /** The progress of the creation of the new project [name], which carries on whichever page is open. */
    @Serializable
    data class NewAppProgress(val name: String) : Route

    /** The wishlist of one app, by its repo `owner/name`: the Markdown files of its `wishlist/` directory. */
    @Serializable
    data class Wishlist(val repo: String) : Route

    /** The wishlists of all apps as one list, grouped by app. */
    @Serializable
    data object AllWishlists : Route

    /** Where an app is deleted and removed from `apps.json`, by its repo `owner/name`. */
    @Serializable
    data class RemoveApp(val repo: String) : Route

    @Serializable
    data object Settings : Route

    @Serializable
    data object Debug : Route

    @Serializable
    data object Logs : Route

    @Serializable
    data object Crashes : Route

    @Serializable
    data object Network : Route
}
