package com.lukeneedham.apphub.data

import com.lukeneedham.apphub.domain.AppRepoSource

/** The apps of `apps.json` of ci-workflows, from GitHub. */
class GithubAppRepoSource(private val api: GithubApi) : AppRepoSource {
    override suspend fun repos(): Set<String> = api.commonApps()
}
