package com.lukeneedham.apphub.data

import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.MergeRefusedException
import com.lukeneedham.apphub.domain.MergeSource
import com.lukeneedham.apphub.domain.MissingPermissionException
import com.lukeneedham.apphub.domain.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException

/** Ktor: [client] is the one of [KtorGithubApi]. Merging needs the token of Settings to have Pull requests: read and write on the repo. */
class KtorMergeApi(
    private val client: HttpClient,
    private val tokenStore: TokenStore,
) : MergeSource {

    override suspend fun merge(repo: String, number: Int) {
        val response = client.put("https://api.github.com/repos/$repo/pulls/$number/merge") {
            header(HttpHeaders.Accept, "application/vnd.github+json")
            header("X-GitHub-Api-Version", "2022-11-28")
            // Only ever sent to api.github.com, which is the only host this class talks to
            tokenStore.token.value?.let { header(HttpHeaders.Authorization, "Bearer $it") }
            contentType(ContentType.Application.Json)
            setBody(MergeDto("squash"))
        }
        val code = response.status.value
        if (code == 401) throw InvalidTokenException()
        // A repo the token cannot write to answers 404, like one that is not there
        if (code == 403 || code == 404) throw MissingPermissionException()
        // 405: not mergeable; 409: the head changed; 422: invalid
        if (code == 405 || code == 409 || code == 422) throw MergeRefusedException(refusal(response.bodyAsText()))
        if (!response.status.isSuccess()) throw IOException("GitHub returned $code for the merge of $repo#$number")
    }

    private fun refusal(body: String): String =
        try {
            Json { ignoreUnknownKeys = true; isLenient = true }.decodeFromString<ErrorDto>(body).message
        } catch (e: Exception) {
            null
        } ?: "GitHub would not merge this pull request"
}

@Serializable
private data class MergeDto(val merge_method: String)

@Serializable
private data class ErrorDto(val message: String? = null)
