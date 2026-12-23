package com.lukeneedham.apphub.data

import android.content.Context
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.size.Size
import com.lukeneedham.apphub.domain.repoIconUrl

/**
 * The one way an app's icon is requested, wherever it is drawn. Every request has the same size and the same memory cache key,
 * so whichever place loads an icon first (the [AppIconPreloader] at the start of the app) fills the cache for all of them, and each
 * finds it there on its first frame instead of popping in. The disk cache is never read.
 */
object AppIconRequest {
    private const val sizePx = 256
    private const val millisPerMinute = 60_000L

    /** The icon for drawing: from the memory cache when it is there, fetched (and cached) when it is not, as for an app with no icon yet. */
    fun show(context: Context, repo: String): ImageRequest = build(context, repo, CachePolicy.ENABLED)

    /** The icon fetched anew, whatever the cache holds, and stored in the memory cache for [show] to find. */
    fun refresh(context: Context, repo: String): ImageRequest = build(context, repo, CachePolicy.WRITE_ONLY)

    private fun build(context: Context, repo: String, memory: CachePolicy): ImageRequest =
        ImageRequest.Builder(context)
            // The URL changes every minute, so GitHub's own CDN cache (five minutes, keyed by URL) cannot serve an old icon for long
            .data(repoIconUrl(repo) + "?t=" + System.currentTimeMillis() / millisPerMinute)
            .size(Size(sizePx, sizePx))
            .memoryCacheKey("app-icon:$repo")
            .memoryCachePolicy(memory)
            .diskCachePolicy(CachePolicy.DISABLED)
            .build()
}
