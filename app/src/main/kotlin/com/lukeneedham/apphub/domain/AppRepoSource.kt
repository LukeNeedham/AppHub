package com.lukeneedham.apphub.domain

/** Which repos are apps of ci-workflows: only their wishlists take requests. */
interface AppRepoSource {
    /** The `owner/name` of every app of `apps.json`, lower-cased. */
    suspend fun repos(): Set<String>
}
