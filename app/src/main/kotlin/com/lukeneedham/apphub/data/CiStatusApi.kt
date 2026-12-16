package com.lukeneedham.apphub.data

import com.lukeneedham.apphub.domain.CiCheck
import com.lukeneedham.apphub.domain.CiStatus
import com.lukeneedham.apphub.domain.CiStatusSource
import com.lukeneedham.apphub.domain.InvalidTokenException
import com.lukeneedham.apphub.domain.TokenStore
import com.lukeneedham.apphub.domain.checkRunOf
import com.lukeneedham.apphub.domain.ciStatusOf
import com.lukeneedham.apphub.domain.commitStatusOf
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import java.io.IOException

/** Ktor: [client] is the one of [KtorGithubApi]. Reads the check runs and the commit statuses of the head commit of a PR. */
class KtorCiStatusApi(
    private val client: HttpClient,
    private val tokenStore: TokenStore,
) : CiStatusSource {

    override suspend fun status(repo: String, number: Int): CiStatus {
        val sha = get<PullHeadDto>("https://api.github.com/repos/$repo/pulls/$number").head?.sha
            ?: throw IOException("GitHub did not say which commit $repo#$number is at")
        val runs = get<CheckRunsDto>("https://api.github.com/repos/$repo/commits/$sha/check-runs?per_page=100").check_runs.orEmpty()
        val statuses = get<CombinedStatusDto>("https://api.github.com/repos/$repo/commits/$sha/status").statuses.orEmpty()
        val checks: List<CiCheck> =
            runs.map { checkRunOf(it.name.orEmpty(), it.status, it.conclusion) } +
                statuses.map { commitStatusOf(it.context.orEmpty(), it.state) }
        return ciStatusOf(checks)
    }

    private suspend inline fun <reified T> get(url: String): T {
        val response = client.get(url) {
            header(HttpHeaders.Accept, "application/vnd.github+json")
            header("X-GitHub-Api-Version", "2022-11-28")
            // Only ever sent to api.github.com, which is the only host this class talks to
            tokenStore.token.value?.let { header(HttpHeaders.Authorization, "Bearer $it") }
            // CI changes by the minute: never from the HTTP cache
            header(HttpHeaders.CacheControl, "no-cache")
        }
        val code = response.status.value
        if (code == 401) throw InvalidTokenException()
        if (!response.status.isSuccess()) throw IOException("GitHub returned $code for $url")
        return response.body()
    }
}

@Serializable
private data class PullHeadDto(val head: ShaDto? = null)

@Serializable
private data class ShaDto(val sha: String? = null)

@Serializable
private data class CheckRunsDto(val check_runs: List<CheckRunDto>? = null)

@Serializable
private data class CheckRunDto(val name: String? = null, val status: String? = null, val conclusion: String? = null)

@Serializable
private data class CombinedStatusDto(val statuses: List<StatusDto>? = null)

@Serializable
private data class StatusDto(val context: String? = null, val state: String? = null)
