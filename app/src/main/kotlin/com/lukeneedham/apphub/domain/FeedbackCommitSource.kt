package com.lukeneedham.apphub.domain

import java.io.IOException

/** Where a feedback round is committed. */
interface FeedbackCommitSource {
    /**
     * Commits [files] (paths from the root of [repo]; they replace files that are there) to [branch] as one commit with [message]: either all of them are there or none.
     * With [createFrom] the branch does not exist yet: it is created from the head of that branch (the default branch), with the commit on it.
     * Throws [InvalidTokenException] or [MissingPermissionException] when the token may not write to the repo, [FeedbackBranchMovedException]
     * when the branch kept moving, and an `IOException` otherwise.
     */
    suspend fun commit(repo: String, branch: String, files: List<CommitFile>, message: String, createFrom: String? = null)
}

/** The branch changed again and again while the feedback was being committed, so nothing was committed. */
class FeedbackBranchMovedException(branch: String) : IOException("The branch $branch changed while the feedback was being sent. Nothing was sent: try again.")

/** Where AppHub looks to know whether the directory of a feedback item is still on a branch. */
interface FeedbackItemSource {
    /** True when the directory of the note [noteId] is on [branch] of [repo], false when it is not; null when that cannot be told (the branch is gone). */
    suspend fun exists(repo: String, branch: String, noteId: String): Boolean?
}
