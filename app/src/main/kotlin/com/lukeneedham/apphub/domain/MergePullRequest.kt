package com.lukeneedham.apphub.domain

/** Where a pull request is merged. */
interface MergeSource {
    /**
     * Squash merges the pull request [number] of [repo] (`owner/name`) into its base branch.
     * Throws [InvalidTokenException] or [MissingPermissionException] when the token does not allow it, [MergeRefusedException] when GitHub
     * refuses the merge (a conflict, a failing required check, a draft), and an `IOException` otherwise.
     */
    suspend fun merge(repo: String, number: Int)
}

/** GitHub refused the merge; [message] is its reason. */
class MergeRefusedException(message: String) : Exception(message)
