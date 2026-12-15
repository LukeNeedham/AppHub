package com.lukeneedham.apphub.domain

/** The file of the workflow, in the common repo, that takes an app out of `apps.json` once its repo is deleted (`docs/remove-app.md` there). */
const val REMOVE_APP_WORKFLOW = "remove_app.yml"

/** Where the runs of that workflow are listed, for the user to look at. */
const val REMOVE_APP_RUNS_URL = "https://github.com/$CI_WORKFLOWS_REPO/actions/workflows/$REMOVE_APP_WORKFLOW"

/** The inputs of the workflow for the app [name], whose repo is deleted. */
fun removeAppDispatchInputs(name: String): Map<String, String> = mapOf("name" to name)

/**
 * The page where a repo is deleted: its settings, scrolled to the Danger Zone. Only the user can delete a repo, there: AppHub
 * holds no token that can, and neither does the common repo.
 */
fun deleteRepoUrl(repo: String) = "https://github.com/$repo/settings#danger-zone"

/** Whether a repo still exists, as far as AppHub could tell. */
enum class RepoState { Checking, Exists, Gone, Unknown }

/** Where the removal of an app from `apps.json` starts. */
interface RemoveAppSource {
    /** Whether the repo `owner/name` still exists: GitHub answers 404 when it is gone. Throws `IOException` when it cannot tell. */
    suspend fun repoExists(repo: String): Boolean

    /**
     * Starts the workflow that removes the app [name] from `apps.json`. It checks again that the repo is gone, and refuses if it is not.
     * Throws [InvalidTokenException] or [MissingPermissionException] when the token does not allow it, and an `IOException` otherwise.
     */
    suspend fun cleanUp(name: String)
}
