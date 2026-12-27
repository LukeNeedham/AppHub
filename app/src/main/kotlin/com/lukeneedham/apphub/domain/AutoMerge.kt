package com.lukeneedham.apphub.domain

import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Reads the fields of `PRs/<branch>/pr.json` (`docs/pr-description.md` in ci-workflows) that change how a PR is shown: a PR that says
 * `"automerge": true` is merged by CI once every job has passed, and one that says `"libraryPreview": true` is the draft PR that tries a
 * pre-release of the `common` library and is never merged. The title is not looked at.
 */
object PrFile {
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private class Data(val automerge: Boolean? = null, val libraryPreview: Boolean? = null)

    /** What the file of a PR says about it. */
    data class Flags(val autoMerge: Boolean = false, val libraryPreview: Boolean = false)

    /** The flags that [text], the content of a `pr.json`, sets; none when it is missing or is wrong. */
    fun flags(text: String?): Flags {
        val data = text?.let { runCatching { json.decodeFromString<Data>(it) }.getOrNull() } ?: return Flags()
        return Flags(autoMerge = data.automerge == true, libraryPreview = data.libraryPreview == true)
    }

    /** True when [text], the content of a `pr.json`, says `"automerge": true`; false when it does not, is missing or is wrong. */
    fun isAutoMerge(text: String?): Boolean = flags(text).autoMerge

    /** True when [text], the content of a `pr.json`, says `"libraryPreview": true`; false when it does not, is missing or is wrong. */
    fun isLibraryPreview(text: String?): Boolean = flags(text).libraryPreview

    /** The path of the file of the PR from [branch]: the branch name is the directory. */
    fun pathOf(branch: String): String = "PRs/$branch/pr.json"
}

/** The user's choices in Settings that change what Home lists. */
interface DisplaySettings {
    /** Whether PRs that merge themselves (`automerge` in their `pr.json`) are listed; off by default. */
    val showAutoMergePrs: StateFlow<Boolean>

    fun setShowAutoMergePrs(show: Boolean)
}
