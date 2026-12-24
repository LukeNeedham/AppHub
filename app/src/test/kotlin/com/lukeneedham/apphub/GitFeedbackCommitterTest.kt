package com.lukeneedham.apphub

import com.lukeneedham.apphub.data.BranchMovedException
import com.lukeneedham.apphub.data.GitDataApi
import com.lukeneedham.apphub.data.GitFeedbackCommitter
import com.lukeneedham.apphub.data.TreeEntry
import com.lukeneedham.apphub.domain.FeedbackBranchMovedException
import com.lukeneedham.apphub.domain.CommitFile
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class GitFeedbackCommitterTest {
    private class FakeGit(var moves: MutableList<Boolean>, var blobFailsAt: Int? = null) : GitDataApi {
        val calls = mutableListOf<String>()
        var heads = 0
        var blobs = 0
        override suspend fun branchHead(repo: String, branch: String): String { heads++; calls += "head"; return "head$heads" }
        override suspend fun treeOf(repo: String, commitSha: String): String { calls += "tree-of $commitSha"; return "tree-$commitSha" }
        override suspend fun createBlob(repo: String, bytes: ByteArray): String {
            blobs++
            if (blobs == blobFailsAt) throw IOException("upload failed")
            calls += "blob"
            return "blob$blobs"
        }
        override suspend fun createTree(repo: String, baseTree: String, entries: List<TreeEntry>): String { calls += "tree $baseTree ${entries.map { it.path to it.blobSha }}"; return "newtree" }
        override suspend fun createCommit(repo: String, message: String, tree: String, parent: String): String { calls += "commit on $parent"; return "commit-$parent" }
        override suspend fun createBranch(repo: String, branch: String, commitSha: String) { calls += "create $branch at $commitSha" }
        override suspend fun moveBranch(repo: String, branch: String, commitSha: String) {
            calls += "move $commitSha"
            if (!moves.removeAt(0)) throw BranchMovedException(branch)
        }
    }

    private val files = listOf(CommitFile("PRs/b/feedback/r/n1.md", byteArrayOf(1)), CommitFile("PRs/b/feedback/r/n1-c1.png", byteArrayOf(2)))

    @Test
    fun uploadsBlobsThenOneTreeOneCommitAndMovesTheBranch() = runTest {
        val git = FakeGit(mutableListOf(true))
        GitFeedbackCommitter(git).commit("o/r", "b", files, "msg")
        assertEquals(
            listOf("blob", "blob", "head", "tree-of head1", "tree tree-head1 [(PRs/b/feedback/r/n1.md, blob1), (PRs/b/feedback/r/n1-c1.png, blob2)]", "commit on head1", "move commit-head1"),
            git.calls,
        )
    }

    @Test
    fun aNewBranchIsCreatedAtTheCommitOnTopOfTheDefaultBranch() = runTest {
        val git = FakeGit(mutableListOf())
        GitFeedbackCommitter(git).commit("o/r", "claude/new", files, "msg", createFrom = "main")
        assertEquals(
            listOf("blob", "blob", "head", "tree-of head1", "tree tree-head1 [(PRs/b/feedback/r/n1.md, blob1), (PRs/b/feedback/r/n1-c1.png, blob2)]", "commit on head1", "create claude/new at commit-head1"),
            git.calls,
        )
    }

    @Test
    fun aBranchThatMovedIsRetriedOnceFromTheNewHeadWithTheSameBlobs() = runTest {
        val git = FakeGit(mutableListOf(false, true))
        GitFeedbackCommitter(git).commit("o/r", "b", files, "msg")
        assertEquals(2, git.blobs)
        assertEquals("move commit-head2", git.calls.last())
    }

    @Test
    fun aBranchThatKeepsMovingFailsWithNothingCommitted() = runTest {
        val git = FakeGit(mutableListOf(false, false))
        val result = runCatching { GitFeedbackCommitter(git).commit("o/r", "b", files, "msg") }
        assertTrue(result.exceptionOrNull() is FeedbackBranchMovedException)
    }

    @Test
    fun aFailedUploadNeverReachesTheBranch() = runTest {
        val git = FakeGit(mutableListOf(true), blobFailsAt = 2)
        val result = runCatching { GitFeedbackCommitter(git).commit("o/r", "b", files, "msg") }
        assertTrue(result.exceptionOrNull() is IOException)
        assertTrue(git.calls.none { it.startsWith("move") || it.startsWith("commit") })
    }
}
