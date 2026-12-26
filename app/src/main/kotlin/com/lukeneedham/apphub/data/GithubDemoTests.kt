package com.lukeneedham.apphub.data

import com.lukeneedham.apphub.domain.DemoTestLocator
import com.lukeneedham.apphub.domain.DemoTestSource
import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException

/** Finds a UI test on the branch of the PR: the tree of the branch for the file, the file for the line. */
class GithubDemoTests(private val api: GithubApi) : DemoTestSource {
    override suspend fun urlOf(repo: String, branch: String, test: String): String =
        try {
            val path = DemoTestLocator.pathOf(api.filePaths(repo, branch), test)
            if (path == null) {
                DemoTestLocator.branchUrl(repo, branch)
            } else {
                val line = api.fileOnBranch(repo, path, branch)?.let { DemoTestLocator.lineOf(it, test) }
                DemoTestLocator.urlOf(repo, branch, path, line)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.w("Could not find the test $test on $repo $branch", e)
            DemoTestLocator.branchUrl(repo, branch)
        }
}
