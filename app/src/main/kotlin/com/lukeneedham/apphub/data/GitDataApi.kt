package com.lukeneedham.apphub.data

import java.io.IOException

/** The calls of GitHub's Git Data API that a commit of several files takes. [repo] is `owner/name`. */
interface GitDataApi {
    /** The sha of the commit [branch] points at. Throws [NotFoundException] when there is no such branch (or the token cannot see it). */
    suspend fun branchHead(repo: String, branch: String): String

    /** The sha of the tree of the commit [commitSha]. */
    suspend fun treeOf(repo: String, commitSha: String): String

    /** Uploads [bytes] as a blob and returns its sha. */
    suspend fun createBlob(repo: String, bytes: ByteArray): String

    /** A tree on top of [baseTree] with the files [entries] (path and blob sha) added or replaced; returns its sha. */
    suspend fun createTree(repo: String, baseTree: String, entries: List<TreeEntry>): String

    /** A commit of [tree] on top of [parent]; returns its sha. It is not on any branch yet. */
    suspend fun createCommit(repo: String, message: String, tree: String, parent: String): String

    /** Creates [branch] at [commitSha]. Throws an `IOException` when the branch exists already. */
    suspend fun createBranch(repo: String, branch: String, commitSha: String)

    /** Moves [branch] to [commitSha], which must be a fast-forward. Throws [BranchMovedException] when it is not (the branch moved meanwhile). */
    suspend fun moveBranch(repo: String, branch: String, commitSha: String)
}

/** One file of a tree: [path] from the root of the repo, [blobSha] its content. */
data class TreeEntry(val path: String, val blobSha: String)

/** The branch is no longer where it was read, so a commit on top of that is not a fast-forward. */
class BranchMovedException(branch: String) : IOException("The branch $branch moved")
