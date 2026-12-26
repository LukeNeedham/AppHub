package com.lukeneedham.apphub.domain

/** Where the source of a demo's UI test is on GitHub. */
interface DemoTestSource {
    /**
     * The GitHub page of the test `Class.method` as it is on [branch] of [repo] (`owner/name`): the file at the line of the method; when the test
     * cannot be found, the branch. Never throws.
     */
    suspend fun urlOf(repo: String, branch: String, test: String): String
}
