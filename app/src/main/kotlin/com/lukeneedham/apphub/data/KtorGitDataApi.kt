package com.lukeneedham.apphub.data

import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.MissingPermissionException
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import com.lukeneedham.apphub.domain.TokenStore
import java.io.IOException
import java.net.URLEncoder
import java.util.Base64

/** [GitDataApi] over Ktor, with the token of Settings (Contents: read and write). [client] is the one of [KtorGithubApi]. */
class KtorGitDataApi(
    private val client: HttpClient,
    private val tokenStore: TokenStore,
) : GitDataApi {

    override suspend fun branchHead(repo: String, branch: String): String =
        checked(client.get("$API/$repo/git/ref/heads/${GithubPaths.of(branch)}") { githubRequest() }, "branch $branch")
            .body<RefDto>().obj?.sha ?: throw IOException("GitHub gave no head for $branch")

    override suspend fun treeOf(repo: String, commitSha: String): String =
        checked(client.get("$API/$repo/git/commits/$commitSha") { githubRequest() }, "commit $commitSha")
            .body<CommitDto>().tree?.sha ?: throw IOException("GitHub gave no tree for $commitSha")

    override suspend fun createBlob(repo: String, bytes: ByteArray): String =
        checked(
            client.post("$API/$repo/git/blobs") {
                githubRequest()
                setBody(BlobBody(Base64.getEncoder().encodeToString(bytes), "base64"))
            },
            "a blob",
        ).body<GitShaDto>().sha ?: throw IOException("GitHub gave no sha for a blob")

    override suspend fun createTree(repo: String, baseTree: String, entries: List<TreeEntry>): String =
        checked(
            client.post("$API/$repo/git/trees") {
                githubRequest()
                setBody(TreeBody(baseTree, entries.map { TreeEntryBody(it.path, "100644", "blob", it.blobSha) }))
            },
            "a tree",
        ).body<GitShaDto>().sha ?: throw IOException("GitHub gave no sha for a tree")

    override suspend fun createCommit(repo: String, message: String, tree: String, parent: String): String =
        checked(
            client.post("$API/$repo/git/commits") {
                githubRequest()
                setBody(CommitBody(message, tree, listOf(parent)))
            },
            "a commit",
        ).body<GitShaDto>().sha ?: throw IOException("GitHub gave no sha for a commit")

    override suspend fun createBranch(repo: String, branch: String, commitSha: String) {
        checked(
            client.post("$API/$repo/git/refs") {
                githubRequest()
                setBody(CreateRefBody("refs/heads/$branch", commitSha))
            },
            "branch $branch",
        )
    }

    override suspend fun moveBranch(repo: String, branch: String, commitSha: String) {
        val response = client.patch("$API/$repo/git/refs/heads/${GithubPaths.of(branch)}") {
            githubRequest()
            // Never forced: a branch that moved is read again, not overwritten
            setBody(MoveBody(commitSha, force = false))
        }
        // 422 "Update is not a fast forward"
        if (response.status.value == 422) throw BranchMovedException(branch)
        checked(response, "branch $branch")
    }

    private fun HttpRequestBuilder.githubRequest() {
        header(HttpHeaders.Accept, "application/vnd.github+json")
        header("X-GitHub-Api-Version", "2022-11-28")
        // Only ever sent to api.github.com, which is the only host this class talks to
        tokenStore.token.value?.let { header(HttpHeaders.Authorization, "Bearer $it") }
        contentType(ContentType.Application.Json)
    }

    private fun checked(response: HttpResponse, what: String): HttpResponse {
        val code = response.status.value
        if (code == 401) throw InvalidTokenException()
        // A repo the token cannot write to answers 404 or 403, like one that is not there
        if (code == 403 || code == 404) throw MissingPermissionException()
        if (!response.status.isSuccess()) throw IOException("GitHub returned $code for $what")
        return response
    }

    private companion object {
        const val API = "https://api.github.com/repos"
    }
}

/** Path segments of a branch or a file as they go in a GitHub URL. */
internal object GithubPaths {
    /** [path] with each segment encoded and the `/` between them kept. */
    fun of(path: String): String = path.split('/').joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
}

@Serializable
private data class RefDto(@SerialName("object") val obj: GitShaDto? = null)

@Serializable
private data class CommitDto(val tree: GitShaDto? = null)

@Serializable
private data class GitShaDto(val sha: String? = null)

@Serializable
private data class BlobBody(val content: String, val encoding: String)

@Serializable
private data class TreeEntryBody(val path: String, val mode: String, val type: String, val sha: String)

@Serializable
private data class TreeBody(@SerialName("base_tree") val baseTree: String, val tree: List<TreeEntryBody>)

@Serializable
private data class CommitBody(val message: String, val tree: String, val parents: List<String>)

@Serializable
private data class CreateRefBody(val ref: String, val sha: String)

@Serializable
private data class MoveBody(val sha: String, val force: Boolean)
