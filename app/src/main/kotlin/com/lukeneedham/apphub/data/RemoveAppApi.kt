package com.lukeneedham.apphub.data

import com.lukeneedham.apphub.domain.CI_WORKFLOWS_REPO
import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.MissingPermissionException
import com.lukeneedham.apphub.domain.NEW_APP_REF
import com.lukeneedham.apphub.domain.REMOVE_APP_WORKFLOW
import com.lukeneedham.apphub.domain.RemoveAppSource
import com.lukeneedham.apphub.domain.TokenStore
import com.lukeneedham.apphub.domain.removeAppDispatchInputs
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import java.io.IOException

/**
 * Ktor: [client] is the one of [KtorGithubApi], with JSON bodies. The workflow call needs [tokenStore]'s token (the one of Settings) to
 * have the Actions permission on the common repo, like the one of New App. Nothing here can delete a repo.
 */
class KtorRemoveAppApi(
    private val client: HttpClient,
    private val tokenStore: TokenStore,
) : RemoveAppSource {

    override suspend fun repoExists(repo: String): Boolean {
        val response = client.get("https://api.github.com/repos/$repo") {
            authorize(tokenStore.token.value)
            // The answer changes the moment the repo is deleted: never from the HTTP cache
            header(HttpHeaders.CacheControl, "no-cache")
        }
        return when (response.status.value) {
            404 -> false
            else -> {
                if (!response.status.isSuccess()) throw IOException("GitHub returned ${response.status.value}")
                true
            }
        }
    }

    override suspend fun cleanUp(name: String) {
        val response = client.post("https://api.github.com/repos/$CI_WORKFLOWS_REPO/actions/workflows/$REMOVE_APP_WORKFLOW/dispatches") {
            authorize(tokenStore.token.value)
            contentType(ContentType.Application.Json)
            setBody(DispatchDto(NEW_APP_REF, removeAppDispatchInputs(name)))
        }
        val code = response.status.value
        if (code == 401) throw InvalidTokenException()
        if (code == 403 || code == 404) throw MissingPermissionException()
        if (!response.status.isSuccess()) throw IOException("GitHub returned $code: ${response.bodyAsText().take(MAX_ERROR_TEXT)}")
    }

    /** Only ever sent to api.github.com, which is the only host this class talks to. */
    private fun HttpRequestBuilder.authorize(token: String?) {
        header(HttpHeaders.Accept, "application/vnd.github+json")
        header("X-GitHub-Api-Version", "2022-11-28")
        token?.let { header(HttpHeaders.Authorization, "Bearer $it") }
    }

    private companion object {
        const val MAX_ERROR_TEXT = 300
    }
}
