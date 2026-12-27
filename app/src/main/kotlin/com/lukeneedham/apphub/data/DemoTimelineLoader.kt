package com.lukeneedham.apphub.data

import com.lukeneedham.apphub.domain.DemoTimeline
import com.lukeneedham.apphub.domain.DemoTimelineReader
import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** Fetches the JSON timeline of a clip through the app's one OkHttp client (so the request shows on the network page). Never throws: no timeline is no overlay. */
class DemoTimelineLoader(private val client: OkHttpClient) {
    /** The timeline at [url], or null when there is none (404), it cannot be read, or the request failed. */
    suspend fun load(url: String): DemoTimeline? = withContext(Dispatchers.IO) {
        try {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) {
                    Logger.w("Demo timeline $url answered ${response.code}")
                    null
                } else {
                    DemoTimelineReader.read(response.body?.string())
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.w("Demo timeline $url could not be loaded", e)
            null
        }
    }
}
