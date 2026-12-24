package com.lukeneedham.apphub.data

import com.lukeneedham.apphub.domain.FeedbackRound
import com.lukeneedham.apphub.domain.FeedbackItemSource
import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.RateLimitException
import com.lukeneedham.apphub.domain.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import java.io.IOException

/**
 * Asks the contents API whether the directory of a feedback item is on the branch. Revalidated on every call (`no-cache`): the answer is cached by its
 * ETag in the HTTP cache of [client], so a directory that did not change costs a `304`, which does not count against the rate limit.
 */
class KtorFeedbackItemApi(
    private val client: HttpClient,
    private val tokenStore: TokenStore,
) : FeedbackItemSource {

    override suspend fun exists(repo: String, branch: String, noteId: String): Boolean? {
        val directory = FeedbackRound.directory(branch, noteId).trimEnd('/')
        val ref = GithubPaths.of(branch)
        val response = status("https://api.github.com/repos/$repo/contents/${GithubPaths.of(directory)}?ref=$ref")
        if (response == 404) {
            // A deleted branch (a merged PR) hides everything on it: that is not the round being deleted
            return if (status("https://api.github.com/repos/$repo/git/ref/heads/${GithubPaths.of(branch)}") == 404) null else false
        }
        return true
    }

    /** The status code of a GET, 404 included; other failures throw. */
    private suspend fun status(url: String): Int {
        val response = client.get(url) {
            header(HttpHeaders.Accept, "application/vnd.github+json")
            header("X-GitHub-Api-Version", "2022-11-28")
            // Only ever sent to api.github.com, which is the only host this class talks to
            tokenStore.token.value?.let { header(HttpHeaders.Authorization, "Bearer $it") }
            header(HttpHeaders.CacheControl, "no-cache")
        }
        val code = response.status.value
        if (code == 401) throw InvalidTokenException()
        if ((code == 403 || code == 429) && response.headers["X-RateLimit-Remaining"] == "0") {
            throw RateLimitException(response.headers["X-RateLimit-Reset"]?.toLongOrNull())
        }
        if (code != 404 && !response.status.isSuccess()) throw IOException("GitHub returned $code for $url")
        return code
    }
}
