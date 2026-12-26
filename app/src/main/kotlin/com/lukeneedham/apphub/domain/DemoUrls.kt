package com.lukeneedham.apphub.domain

/**
 * Where the clips are: the branch `demos` of the app's own repo holds `demos/<pr>/<Class>.<method>/<title-slug>.mp4`, and a clip is
 * served from `raw.githubusercontent.com`. Clips are deleted from the branch when the PR closes, so a clip may answer 404.
 */
object DemoUrls {
    const val branch = "demos"

    /** The URL of the file [path] (as the `manifest.json` of the branch lists it) of the repo `owner/name`. */
    fun of(repo: String, path: String): String =
        "https://raw.githubusercontent.com/$repo/$branch/${path.trim().trimStart('/').split('/').joinToString("/") { encodeSegment(it) }}"

    private fun encodeSegment(segment: String): String =
        buildString {
            segment.toByteArray(Charsets.UTF_8).forEach { byte ->
                val c = byte.toInt().toChar()
                if (byte >= 0 && (c.isLetterOrDigit() || c in "-._~")) append(c) else append("%%%02X".format(byte.toInt() and 0xFF))
            }
        }

    /** Whether [url] is one we can hand to a player: http or https. */
    fun isPlayable(url: String): Boolean = url.startsWith("https://") || url.startsWith("http://")
}
