package com.lukeneedham.apphub.domain

import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Reads the `automerge` field of `PRs/<branch>/pr.json` (`docs/pr-description.md` in ci-workflows): a PR that says
 * `"automerge": true` is merged by CI once every job has passed. The title is not looked at.
 */
object PrFile {
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private class Data(val automerge: Boolean? = null)

    /** True when [text], the content of a `pr.json`, says `"automerge": true`; false when it does not, is missing or is wrong. */
    fun isAutoMerge(text: String?): Boolean =
        text != null && runCatching { json.decodeFromString<Data>(text).automerge == true }.getOrDefault(false)

    /** The path of the file of the PR from [branch]: the branch name is the directory. */
    fun pathOf(branch: String): String = "PRs/$branch/pr.json"
}

/** The user's choices in Settings that change what Home lists. */
interface DisplaySettings {
    /** Whether PRs that merge themselves (`automerge` in their `pr.json`) are listed; off by default. */
    val showAutoMergePrs: StateFlow<Boolean>

    fun setShowAutoMergePrs(show: Boolean)
}
