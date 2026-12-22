package com.lukeneedham.apphub.domain

/** Whose public repositories are listed. */
const val GITHUB_OWNER = "LukeNeedham"

/** The host of the links that open a pull request's page in the app. */
const val DEEP_LINK_HOST = "www.lukeneedham.com"

/**
 * The first path segment of every app link of Luke's apps, `https://www.lukeneedham.com/applink/<app>/...`. The host also serves a
 * personal website, so the links live under a path of their own that nothing on the site links to. Keep it in step with `pathPrefix`
 * in the manifest and with the link in ci-workflows' `android_pr_build.yml`.
 */
const val DEEP_LINK_ROOT = "applink"

/** The segment after [DEEP_LINK_ROOT] that is AppHub's: `https://www.lukeneedham.com/applink/apphub/...`. */
const val DEEP_LINK_PREFIX = "apphub"

/** What a link opens. */
sealed interface LinkTarget {
    data class PullRequest(val ref: PullRequestRef) : LinkTarget

    /** The page of one app, by its repo `owner/name`. */
    data class App(val repo: String) : LinkTarget
}

/** A pull request by repo (`owner/name`) and number: what the app's pages use once a link's id has been resolved to its repo. */
data class PullRequestRef(val repo: String, val number: Int) {
    val key: String get() = "$repo#$number"
}

/** A pull request as a link names it: the app's AppHub [id] and the PR [number], which repeat across apps. */
data class PullRequestLink(val id: String, val number: Int)

/**
 * Links name an app by its AppHub id only, never by its repo name: the id is the `id` of its entry in ci-workflows'
 * `apps.json`, which does not change when the repo or the package is renamed, and `MainActivity` turns it into the repo.
 */
object DeepLink {

    /**
     * The pull request [uri] points to, `https://www.lukeneedham.com/applink/apphub/pr/<id>/<number>`, or null if it is not a pull request
     * link. The old form without `applink/` (`/apphub/pr/<id>/<number>`) is still read, for links that were already pasted.
     */
    fun parse(uri: String?): PullRequestLink? {
        val segments = appHubSegments(uri) ?: return null
        if (segments.size != 3 || segments[0] != "pr") return null
        val id = segments[1].takeIf { appId.matches(it) } ?: return null
        val number = segments[2].toIntOrNull()?.takeIf { it > 0 } ?: return null
        return PullRequestLink(id, number)
    }

    /**
     * The path segments of an AppHub link after `applink/apphub` (or after the old `apphub`), or null if [uri] is not an https link of
     * [DEEP_LINK_HOST] under one of them.
     */
    private fun appHubSegments(uri: String?): List<String>? {
        if (uri == null || !uri.startsWith("https://")) return null
        val rest = uri.removePrefix("https://")
        if (!rest.substringBefore('/').equals(DEEP_LINK_HOST, ignoreCase = true)) return null
        val segments = rest.substringAfter('/', "").substringBefore('?').substringBefore('#')
            .split('/').filter { it.isNotEmpty() }
        val afterRoot = if (segments.firstOrNull() == DEEP_LINK_ROOT) segments.drop(1) else segments
        if (afterRoot.firstOrNull() != DEEP_LINK_PREFIX) return null
        return afterRoot.drop(1)
    }

    private val appId = Regex("""[a-z0-9]+(-[a-z0-9]+)*""")

    /** The AppHub id [uri] names, for `https://www.lukeneedham.com/applink/apphub/app/<id>` (or the old `/apphub/app/<id>`), or null if it is not an app link. */
    fun parseAppId(uri: String?): String? {
        val segments = appHubSegments(uri) ?: return null
        if (segments.size != 2 || segments[0] != "app") return null
        return segments[1].takeIf { appId.matches(it) }
    }
}

/**
 * `https://www.lukeneedham.com/applink/apphub/app/<id>`: the page of one app. The id is the `id` of its entry in ci-workflows'
 * `apps.json`, so it does not change when the repo or the package is renamed.
 */
fun appDeepLink(id: String) = "https://$DEEP_LINK_HOST/$DEEP_LINK_ROOT/$DEEP_LINK_PREFIX/app/$id"
