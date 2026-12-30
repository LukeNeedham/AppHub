package com.lukeneedham.apphub.domain

/** The branch whose latest build is shown. */
const val MAIN_BRANCH = "main"

/** The rolling pre-release every app's main build publishes the debug APK to (ci-workflows `android_main_build.yml`). */
const val MAIN_RELEASE_TAG = "main-build"

/** The stacks of `apps.json` that are websites: they have no APK. */
val WEBSITE_STACKS = setOf("next-js", "web-toy")

/** The one asset of [MAIN_RELEASE_TAG]: the APK. */
const val MAIN_APK_ASSET = "app-debug.apk"

/**
 * The latest build of main: the APK of the release [MAIN_RELEASE_TAG], which CI replaces on every push to main.
 * [commit] is the commit it was built from, [downloadUrl] a public link to the APK, and [builtAtMillis] when it was
 * uploaded, if known.
 */
data class MainApk(val commit: String, val downloadUrl: String, val builtAtMillis: Long? = null)

/** A build of main that CI is running: of [commit], with its run on GitHub at [url]. */
data class MainRun(val commit: String?, val url: String?)

/** Where the builds of main come from. */
interface MainBuildSource {
    /** The latest main build of the repo; null when it has none (no such release), or when there is no token to ask with. */
    suspend fun status(repo: String): MainApk?

    /**
     * The build of main that is queued or running now; null when there is none, when it cannot be read, or for a website, which has
     * no APK. Ask before [status], so that the release of a repo that is building is read anew.
     */
    suspend fun running(repo: String): MainRun? = null

    /**
     * The production deployment of a website (stack `next-js`): the `productionUrl` of its entry in `apps.json` of the common repo.
     * Null for an app, and for a website whose entry has none yet.
     */
    suspend fun productionUrl(repo: String): String? = null

    /** The `stack` of the repo in `apps.json` of the common repo, as written there (`kmp`, `next-js`, `web-toy`, `webview`); null when it has none. */
    suspend fun stack(repo: String): String? = null
}

/** A production URL as written in `apps.json`: `http(s)` only, with `https://` added when there is no scheme; null when blank or not a web address. */
fun normalizeProductionUrl(raw: String?): String? {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty() || text.any { it.isWhitespace() }) return null
    val url = if ("://" in text) text else "https://$text"
    val host = url.substringAfter("://").substringBefore('/').substringBefore('?').substringBefore('#')
    val isWeb = url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)
    return if (isWeb && host.isNotEmpty()) url else null
}

/** A build that can be downloaded and installed: a PR's, or one of main. [key] is unique across both. */
data class ApkOffer(val key: String, val repo: String, val buildId: String, val fileName: String)

enum class MainPhase { Ready, Installed }

/**
 * The latest main build of one repo as the home screen shows it. [apk] is the published one, null when there is none to offer yet;
 * [building] is the run that is making a newer one, if any.
 */
data class MainBuildItem(
    val repo: String,
    val apk: MainApk?,
    val download: DownloadState,
    val install: InstallStatus,
    val building: MainRun? = null,
) {
    val key: String get() = mainKey(repo)

    val offer: ApkOffer?
        get() = apk?.let { ApkOffer(key, repo, it.commit, "${repo.replace('/', '_')}-main-${it.commit}.apk") }

    val phase: MainPhase
        get() = if (install == InstallStatus.Installed) MainPhase.Installed else MainPhase.Ready
}

fun mainKey(repo: String) = "$repo@$MAIN_BRANCH"

fun shortCommit(sha: String) = sha.take(7)
