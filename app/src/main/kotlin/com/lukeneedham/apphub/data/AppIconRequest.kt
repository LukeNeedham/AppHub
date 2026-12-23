package com.lukeneedham.apphub.data

import android.content.Context
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.size.Size
import com.lukeneedham.apphub.domain.repoIconUrl

/**
 * The one way an app's icon is requested, wherever it is drawn. Every request has the same size and the same memory cache key,
 * so whichever place loads an icon first (the [AppIconPreloader] at the start of the app) fills the cache for all of them, and each
 * finds it there on its first frame instead of popping in. The icons are also kept on disk under a stable key, so the last fetched icon
 * is shown even when the app is opened offline, however old it is.
 */
object AppIconRequest {
    private const val sizePx = 256
    private const val millisPerMinute = 60_000L
    private const val staleSeconds = 10 * 365 * 24 * 3600L

    /**
     * The icon for drawing: from the memory cache, else from the disk cache however stale (`max-stale`), and only fetched when the app
     * has no copy yet. A failed fetch leaves an earlier copy as it was.
     */
    fun show(context: Context, repo: String): ImageRequest =
        build(context, repo, CachePolicy.ENABLED).newBuilder()
            .httpHeaders(NetworkHeaders.Builder().add("Cache-Control", "max-stale=$staleSeconds").build())
            .build()

    /** The icon fetched anew, whatever the caches hold, and stored in the memory and disk caches for [show] to find. */
    fun refresh(context: Context, repo: String): ImageRequest = build(context, repo, CachePolicy.WRITE_ONLY)

    private fun build(context: Context, repo: String, cache: CachePolicy): ImageRequest =
        ImageRequest.Builder(context)
            // The URL changes every minute, so GitHub's own CDN cache (five minutes, keyed by URL) cannot serve an old icon for long
            .data(repoIconUrl(repo) + "?t=" + System.currentTimeMillis() / millisPerMinute)
            .size(Size(sizePx, sizePx))
            .memoryCacheKey("app-icon:$repo")
            .memoryCachePolicy(cache)
            .diskCacheKey("app-icon:$repo")
            .diskCachePolicy(cache)
            .build()
}
