package com.lukeneedham.apphub.data

import com.lukeneedham.apphub.domain.FeedbackBranchMovedException
import com.lukeneedham.apphub.domain.FeedbackCommitSource
import com.lukeneedham.apphub.domain.CommitFile

/**
 * Commits files to a branch in one commit through the Git Data API: blobs, a tree on top of the branch head, a commit, and then the branch
 * is moved. Nothing is visible until the last step, so a failure before it leaves nothing half-committed (only unreferenced blobs, which GitHub drops).
 */
class GitFeedbackCommitter(private val api: GitDataApi) : FeedbackCommitSource {
    override suspend fun commit(repo: String, branch: String, files: List<CommitFile>, message: String, createFrom: String?) {
        // The blobs do not depend on the head, so a retry reuses them
        val entries = files.map { TreeEntry(it.name, api.createBlob(repo, it.bytes)) }
        if (createFrom != null) {
            // A new branch: the commit goes on top of the head of the default branch, and the branch is created at it
            val head = api.branchHead(repo, createFrom)
            val tree = api.createTree(repo, api.treeOf(repo, head), entries)
            api.createBranch(repo, branch, api.createCommit(repo, message, tree, head))
            return
        }
        repeat(ATTEMPTS) {
            val head = api.branchHead(repo, branch)
            val tree = api.createTree(repo, api.treeOf(repo, head), entries)
            val commit = api.createCommit(repo, message, tree, head)
            try {
                api.moveBranch(repo, branch, commit)
                return
            } catch (e: BranchMovedException) {
                // Another commit (the CI pushes one after every push) got there first: start again from the new head
            }
        }
        throw FeedbackBranchMovedException(branch)
    }

    private companion object {
        /** The first try and one more from the new head. */
        const val ATTEMPTS = 2
    }
}
