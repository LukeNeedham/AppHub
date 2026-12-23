package com.lukeneedham.apphub.data

import android.content.Context
import coil3.SingletonImageLoader
import com.lukeneedham.apphub.domain.PullRequestSource
import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

/**
 * Fetches the icon of every app into the memory and disk caches when the app starts, so no page has to wait for one, and fetches them anew every
 * few minutes so a changed icon shows up without a restart. A failed fetch (offline) keeps the icons of the last fetch on disk. The apps of the last run are used at once, the list from GitHub when it arrives.
 */
class AppIconPreloader(private val context: Context, private val apps: PullRequestSource) {

    suspend fun run() {
        load(apps.cachedRepositories())
        try {
            load(apps.repositories())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.w("Could not list the apps to preload their icons", e, tag = "Icons")
        }
        while (true) {
            delay(refreshMillis)
            load(apps.cachedRepositories())
        }
    }

    private suspend fun load(repos: List<String>) {
        val loader = SingletonImageLoader.get(context)
        coroutineScope {
            repos.distinct().map { repo ->
                async {
                    // An app with no icon is an error result here, not an exception: it is simply asked for again when it is shown
                    loader.execute(AppIconRequest.refresh(context, repo))
                }
            }.awaitAll()
        }
    }

    private companion object {
        const val refreshMillis = 5 * 60_000L
    }
}
