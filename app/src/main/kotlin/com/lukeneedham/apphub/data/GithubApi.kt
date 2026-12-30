package com.lukeneedham.apphub.data

import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.MAIN_BRANCH
import com.lukeneedham.apphub.domain.MAIN_RELEASE_TAG
import com.lukeneedham.apphub.domain.MissingPermissionException
import com.lukeneedham.apphub.domain.RateLimitException
import com.lukeneedham.apphub.domain.RateLimitInfo
import com.lukeneedham.apphub.domain.TokenStore
import com.lukeneedham.apphub.domain.WISHLIST_DIR
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.statement.HttpResponse
import io.ktor.client.request.header
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.io.IOException
import java.net.URLEncoder
import java.util.Base64

/**
 * GitHub REST calls. Without a token only public repos are visible and the limit is 60 requests an hour;
 * with one it is 5,000. The client should have an HTTP cache: GitHub answers with ETags, and a
 * revalidated `304` does not count against the rate limit.
 */
interface GithubApi {
    /** Every open PR, newest activity first. */
    suspend fun openPullRequests(): List<IssueDto>

    /** One PR (or issue) of any state; null when there is none. */
    suspend fun issue(repo: String, number: Int): IssueDto? = null

    /** The `owner/name` of every non-archived repo of the owner, most recently updated first. */
    suspend fun repositories(): List<String>

    /** The `owner/name` of every app listed in `apps.json` of the common repo, lower-cased. */
    suspend fun commonApps(): Set<String>

    /** The `owner/name` of every app of `apps.json` of the common repo that has an `id`, by that id (its AppHub id). */
    suspend fun appRepos(): Map<String, String> = emptyMap()

    /** The `productionUrl` of every website in `apps.json` of the common repo that has one, as written, by `owner/name` lower-cased. */
    suspend fun productionUrls(): Map<String, String> = emptyMap()

    /** The `stack` of every entry of `apps.json` of the common repo that has one, as written (`kmp`, `next-js`, `web-toy`, `webview`), by `owner/name` lower-cased. */
    suspend fun stacks(): Map<String, String> = emptyMap()

    /** The first 100 comments of the PR, oldest first. */
    suspend fun comments(repo: String, number: Int): List<CommentDto>

    /** The release `main-build` (the latest main build, replaced by CI on every push to main); null when the repo has none. */
    suspend fun mainRelease(repo: String): ReleaseDto?

    /** The runs of the main build workflow (`build_main.yml`) on main, newest first; empty when the repo has none. */
    suspend fun mainRuns(repo: String): List<WorkflowRunDto> = emptyList()

    /** The ISO-8601 instant the release tagged [tag] was published; null when there is no such release. */
    suspend fun releasePublishedAt(repo: String, tag: String): String?

    /** The entries of the `wishlist/` directory of [repo]; empty when it has none. */
    suspend fun wishlist(repo: String): List<ContentEntryDto> = emptyList()

    /** The text of [path] on the branch [branch] of [repo]; null when the file is not there. */
    suspend fun fileOnBranch(repo: String, path: String, branch: String): String? = null

    /** The path of every file of [repo] at [ref] (a branch); empty when there is no such ref. */
    suspend fun filePaths(repo: String, ref: String): List<String> = emptyList()

    /** Creates the file [path] of [repo] with [content] on its default branch. Throws [FileExistsException] when there is one. */
    suspend fun createFile(repo: String, path: String, content: String, message: String) {
        throw UnsupportedOperationException("createFile")
    }

    /** The text and sha of the file [path] of [repo] on its default branch. Throws [NotFoundException] when it is not there. */
    suspend fun fileContent(repo: String, path: String): FileContent {
        throw UnsupportedOperationException("fileContent")
    }

    /** Replaces the file [path] of [repo] (whose current blob is [sha]) with [content]. Throws [FileExistsException] when [sha] is out of date. */
    suspend fun updateFile(repo: String, path: String, content: String, sha: String, message: String) {
        throw UnsupportedOperationException("updateFile")
    }

    /** Deletes the file [path] of [repo] (whose current blob is [sha]) with a commit on its default branch. Throws [FileExistsException] when [sha] is out of date. */
    suspend fun deleteFile(repo: String, path: String, sha: String, message: String) {
        throw UnsupportedOperationException("deleteFile")
    }

    /** Checks [token] against GitHub and returns its allowance. Throws [InvalidTokenException] if rejected. */
    suspend fun checkToken(token: String): RateLimitInfo
}

/** Ktor over OkHttp: [client] should be built on an OkHttp engine with the HTTP cache. */
class KtorGithubApi(
    private val client: HttpClient,
    private val owner: String,
    private val tokenStore: TokenStore,
) : GithubApi {

    /**
     * Every open PR of the apps (those of `apps.json`, and the common repo), newest activity first: one request per repo, each revalidated
     * through the HTTP cache, so a repo where nothing changed costs a `304`, which does not count against the rate limit. The search API
     * lists all the repos in one request, but its index lags behind by seconds to a minute, which is the delay of every update that
     * AppHub shows (a build finishing, a merge); the list of a repo is up to date at once.
     */
    override suspend fun openPullRequests(): List<IssueDto> {
        val apps = commonApps() + COMMON_REPO.lowercase()
        val repos = repositories().filter { it.lowercase() in apps }
        return coroutineScope { repos.map { async { pullsOf(it) } }.awaitAll() }
            .flatten()
            .sortedByDescending { it.updatedAt }
    }

    /** The open PRs of [repo]. Revalidated every time: GitHub marks responses max-age=60, so the cache would serve the list unchecked for a minute. */
    private suspend fun pullsOf(repo: String): List<IssueDto> =
        try {
            get<List<IssueDto>>("https://api.github.com/repos/$repo/pulls?state=open&sort=updated&direction=desc&per_page=100", forceNetwork = true)
                // The list of a repo does not say which repo it is of, as the search does
                .map { it.copy(repositoryUrl = "https://api.github.com/repos/$repo") }
        } catch (e: NotFoundException) {
            emptyList()
        }

    override suspend fun issue(repo: String, number: Int): IssueDto? =
        try {
            get<IssueDto>("https://api.github.com/repos/$repo/issues/$number", forceNetwork = true)
        } catch (e: NotFoundException) {
            null
        }

    override suspend fun repositories(): List<String> {
        val names = mutableListOf<String>()
        var page = 1
        while (true) {
            val batch = get<List<RepoDto>>(
                "https://api.github.com/users/$owner/repos?type=owner&sort=updated&per_page=$REPOS_PER_PAGE&page=$page",
            )
            names += batch.filter { it.archived != true }.mapNotNull { it.fullName }
            if (batch.size < REPOS_PER_PAGE) return names
            page++
        }
    }

    private val commonAppsMutex = Mutex()
    private var commonAppsKept: Set<String> = emptySet()
    private var commonAppsKeptUntil = 0L

    /**
     * Read at most once in [commonAppsKeptMs]: a poll asks for it in `openPullRequests` and again in the repository that calls it, and the list
     * of apps changes by a commit to `apps.json`, rarely. A failed read leaves what was kept and fails the caller.
     */
    override suspend fun commonApps(): Set<String> = commonAppsMutex.withLock {
        if (commonAppsKeptUntil <= System.currentTimeMillis()) {
            commonAppsKept = readCommonApps()
            commonAppsKeptUntil = System.currentTimeMillis() + commonAppsKeptMs
        }
        commonAppsKept
    }

    private suspend fun readCommonApps(): Set<String> {
        val file = get<ContentDto>("https://api.github.com/repos/$COMMON_REPO/contents/$COMMON_APPS_FILE", forceNetwork = true)
        val json = String(Base64.getMimeDecoder().decode(file.content.orEmpty()))
        return apiJson.decodeFromString<List<CommonAppDto>>(json)
            .mapNotNull { it.repo?.lowercase() }
            .toSet()
    }

    override suspend fun appRepos(): Map<String, String> {
        val file = get<ContentDto>("https://api.github.com/repos/$COMMON_REPO/contents/$COMMON_APPS_FILE", forceNetwork = true)
        val json = String(Base64.getMimeDecoder().decode(file.content.orEmpty()))
        return apiJson.decodeFromString<List<CommonAppDto>>(json)
            .mapNotNull { app -> app.id?.let { id -> app.repo?.let { repo -> id to repo } } }
            .toMap()
    }

    override suspend fun productionUrls(): Map<String, String> {
        val file = get<ContentDto>("https://api.github.com/repos/$COMMON_REPO/contents/$COMMON_APPS_FILE", forceNetwork = true)
        val json = String(Base64.getMimeDecoder().decode(file.content.orEmpty()))
        return apiJson.decodeFromString<List<CommonAppDto>>(json)
            .mapNotNull { app -> app.productionUrl?.let { url -> app.repo?.lowercase()?.let { it to url } } }
            .toMap()
    }

    override suspend fun stacks(): Map<String, String> {
        val file = get<ContentDto>("https://api.github.com/repos/$COMMON_REPO/contents/$COMMON_APPS_FILE", forceNetwork = true)
        val json = String(Base64.getMimeDecoder().decode(file.content.orEmpty()))
        return apiJson.decodeFromString<List<CommonAppDto>>(json)
            .mapNotNull { app -> app.stack?.takeIf { it.isNotBlank() }?.let { stack -> app.repo?.lowercase()?.let { it to stack } } }
            .toMap()
    }

    override suspend fun comments(repo: String, number: Int): List<CommentDto> =
        // Revalidated every time: the CI edits its comment in place, and a 304 is free of the rate limit
        get("https://api.github.com/repos/$repo/issues/$number/comments?per_page=100", forceNetwork = true)

    override suspend fun mainRelease(repo: String): ReleaseDto? =
        try {
            // Revalidated every time: CI replaces the asset of this release in place, and a 304 is free of the rate limit
            get<ReleaseDto>("https://api.github.com/repos/$repo/releases/tags/$MAIN_RELEASE_TAG", forceNetwork = true)
        } catch (e: NotFoundException) {
            null
        }

    override suspend fun mainRuns(repo: String): List<WorkflowRunDto> =
        try {
            // Revalidated every time: a run starts with any push, and a 304 is free of the rate limit
            get<WorkflowRunsDto>(
                "https://api.github.com/repos/$repo/actions/workflows/$MAIN_WORKFLOW/runs?branch=$MAIN_BRANCH&per_page=1",
                forceNetwork = true,
            ).runs.orEmpty()
        } catch (e: NotFoundException) {
            emptyList()
        }

    override suspend fun releasePublishedAt(repo: String, tag: String): String? =
        try {
            // A release does not change once published, so the HTTP cache may keep it
            get<ReleaseDto>("https://api.github.com/repos/$repo/releases/tags/$tag").let { it.publishedAt ?: it.createdAt }
        } catch (e: NotFoundException) {
            null
        }

    override suspend fun wishlist(repo: String): List<ContentEntryDto> =
        try {
            // Revalidated every time: the wishlist changes with a push, and a 304 is free of the rate limit
            get<List<ContentEntryDto>>("https://api.github.com/repos/$repo/contents/$WISHLIST_DIR", forceNetwork = true)
        } catch (e: NotFoundException) {
            emptyList()
        }

    override suspend fun fileOnBranch(repo: String, path: String, branch: String): String? =
        try {
            val file = get<ContentDto>("https://api.github.com/repos/$repo/contents/$path?ref=${URLEncoder.encode(branch, "UTF-8")}", forceNetwork = true)
            String(Base64.getMimeDecoder().decode(file.content.orEmpty()))
        } catch (e: NotFoundException) {
            null
        }

    override suspend fun filePaths(repo: String, ref: String): List<String> =
        try {
            get<TreeDto>("https://api.github.com/repos/$repo/git/trees/${URLEncoder.encode(ref, "UTF-8")}?recursive=1", forceNetwork = true)
                .tree.orEmpty().filter { it.type == "blob" }.mapNotNull { it.path }
        } catch (e: NotFoundException) {
            emptyList()
        }

    override suspend fun createFile(repo: String, path: String, content: String, message: String) =
        putFile(repo, path, CreateFileDto(message, Base64.getEncoder().encodeToString(content.toByteArray())))

    override suspend fun fileContent(repo: String, path: String): FileContent {
        val file = get<ContentDto>("https://api.github.com/repos/$repo/contents/$path", forceNetwork = true)
        val text = String(Base64.getMimeDecoder().decode(file.content.orEmpty()))
        return FileContent(text, file.sha.orEmpty())
    }

    override suspend fun updateFile(repo: String, path: String, content: String, sha: String, message: String) =
        putFile(repo, path, UpdateFileDto(message, Base64.getEncoder().encodeToString(content.toByteArray()), sha))

    override suspend fun deleteFile(repo: String, path: String, sha: String, message: String) =
        checkFileResponse(
            client.delete("https://api.github.com/repos/$repo/contents/$path") {
                fileRequest()
                setBody(DeleteFileDto(message, sha))
            },
            path,
        )

    private fun HttpRequestBuilder.fileRequest() {
        header(HttpHeaders.Accept, "application/vnd.github+json")
        header("X-GitHub-Api-Version", "2022-11-28")
        // Only ever sent to api.github.com, which is the only host this class talks to
        tokenStore.token.value?.let { header(HttpHeaders.Authorization, "Bearer $it") }
        contentType(ContentType.Application.Json)
    }

    private suspend inline fun <reified B : Any> putFile(repo: String, path: String, body: B) =
        checkFileResponse(
            client.put("https://api.github.com/repos/$repo/contents/$path") {
                fileRequest()
                setBody(body)
            },
            path,
        )

    private fun checkFileResponse(response: HttpResponse, path: String) {
        val code = response.status.value
        if (code == 401) throw InvalidTokenException()
        // A repo the token cannot write to answers 404, like one that is not there
        if (code == 403 || code == 404) throw MissingPermissionException()
        // GitHub refuses to create a file that is there, and to replace one whose sha is out of date
        if (code == 409 || code == 422) throw FileExistsException(path)
        if (!response.status.isSuccess()) throw IOException("GitHub returned $code for $path")
    }

    override suspend fun checkToken(token: String): RateLimitInfo {
        // Always from the network: this is asking whether the token works right now
        val core = get<RateLimitDto>("https://api.github.com/rate_limit", token = token, forceNetwork = true)
            .resources?.core
        // A token that works but whose allowance is unreadable is not rejected: it shows as unknown, never as a crash
        return RateLimitInfo(core?.limit ?: 0, core?.remaining ?: 0)
    }

    private companion object {
        const val COMMON_REPO = "LukeNeedham/ci-workflows"
        const val COMMON_APPS_FILE = "apps.json"
        const val MAIN_WORKFLOW = "build_main.yml"
        const val REPOS_PER_PAGE = 100
        const val commonAppsKeptMs = 30_000L
    }

    private suspend inline fun <reified T> get(
        url: String,
        token: String? = tokenStore.token.value,
        forceNetwork: Boolean = false,
    ): T {
        val response = client.get(url) {
            header(HttpHeaders.Accept, "application/vnd.github+json")
            header("X-GitHub-Api-Version", "2022-11-28")
            // Only ever sent to api.github.com, which is the only host this class talks to
            if (token != null) header(HttpHeaders.Authorization, "Bearer $token")
            if (forceNetwork) header(HttpHeaders.CacheControl, "no-cache")
        }
        val code = response.status.value
        if (code == 401) throw InvalidTokenException()
        if ((code == 403 || code == 429) && response.headers["X-RateLimit-Remaining"] == "0") {
            throw RateLimitException(response.headers["X-RateLimit-Reset"]?.toLongOrNull())
        }
        if (code == 404) throw NotFoundException(url)
        if (!response.status.isSuccess()) throw IOException("GitHub returned $code for $url")
        return response.body()
    }
}

/** The one lenient `Json` of every API call: an unexpected response must never crash the app (docs/networking.md in ci-workflows). */
internal val apiJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    explicitNulls = false
}

/** The client [KtorGithubApi] needs: OkHttp engine on [okHttp], and JSON bodies decoded to DTOs. */
fun githubHttpClient(okHttp: OkHttpClient): HttpClient = HttpClient(OkHttp) {
    engine { preconfigured = okHttp }
    install(ContentNegotiation) {
        json(apiJson)
    }
}

@Serializable
data class IssueDto(
    val number: Int? = null,
    val title: String? = null,
    @SerialName("html_url") val htmlUrl: String? = null,
    @SerialName("repository_url") val repositoryUrl: String? = null,
    val user: UserDto? = null,
    val draft: Boolean? = null,
    val state: String? = null,
    @SerialName("pull_request") val pullRequest: PullRefDto? = null,
    /** Only in the list of pulls: the branch the PR is from. */
    val head: HeadDto? = null,
    val body: String? = null,
    /** Changes on a push or a new comment, but not when a comment is edited. */
    @SerialName("updated_at") val updatedAt: String? = null,
)

/** The `head` of a pull request: [ref] is its branch. */
@Serializable
data class HeadDto(val ref: String? = null)

/** The `pull_request` object of an issue: [mergedAt] is set once the PR was merged. */
@Serializable
data class PullRefDto(@SerialName("merged_at") val mergedAt: String? = null)

@Serializable
data class RepoDto(
    @SerialName("full_name") val fullName: String? = null,
    val archived: Boolean? = null,
)

/** A file from the contents API; [content] is base64 with line breaks. */
@Serializable
data class ContentDto(val content: String? = null, val sha: String? = null)

/** The text of a file and the sha of its blob. */
data class FileContent(val text: String, val sha: String)

/** The body of a call that creates a file; no branch means the default one. */
@Serializable
data class CreateFileDto(val message: String, val content: String)

/** The body of a call that replaces a file, [sha] being the blob it replaces. */
@Serializable
data class UpdateFileDto(val message: String, val content: String, val sha: String)

@Serializable
data class DeleteFileDto(val message: String, val sha: String)

/** The file to create is there already. */
class FileExistsException(path: String) : IOException("GitHub already has the file $path")

/** One entry of a directory listing of the contents API. */
@Serializable
data class ContentEntryDto(val name: String? = null, val type: String? = null)

/** One entry of the common repo's `apps.json`. */
@Serializable
data class CommonAppDto(val repo: String? = null, val id: String? = null, val productionUrl: String? = null, val stack: String? = null)

@Serializable
data class UserDto(val login: String? = null)

@Serializable
data class CommentDto(
    val body: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class RateLimitDto(val resources: RateLimitResourcesDto? = null)

@Serializable
data class RateLimitResourcesDto(val core: RateLimitCoreDto? = null)

@Serializable
data class RateLimitCoreDto(val limit: Int? = null, val remaining: Int? = null)

/** GitHub answered 404: the thing asked for is not there, or the token may not see it. */
class NotFoundException(url: String) : IOException("GitHub returned 404 for $url")

@Serializable
data class ReleaseDto(
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    val body: String? = null,
    val assets: List<AssetDto>? = null,
)

@Serializable
data class AssetDto(
    val name: String? = null,
    /** A public link: release assets of a public repo need no token. */
    @SerialName("browser_download_url") val downloadUrl: String? = null,
    /** ISO-8601 instant the asset was uploaded, which is when its build finished. */
    @SerialName("created_at") val createdAt: String? = null,
)

/** The files of a repo at a ref, as the Git Trees API lists them. */
@kotlinx.serialization.Serializable
internal class TreeDto(val tree: List<TreeItemDto>? = null)

@kotlinx.serialization.Serializable
internal class TreeItemDto(val path: String? = null, val type: String? = null)
