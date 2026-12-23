package com.lukeneedham.apphub.domain

/** An APK being downloaded: [name] is what the user knows it by, [bytes] of [total] (null while unknown) are in. */
data class ActiveDownload(val name: String, val bytes: Long, val total: Long?)

/**
 * Tells the user, outside the app, that downloads are running, and keeps the app's process alive for as long as they are, so that closing
 * the app does not stop them. [show] is called with every download that is running, and with an empty list when none is.
 */
fun interface DownloadNotifier {
    fun show(active: List<ActiveDownload>)
}
