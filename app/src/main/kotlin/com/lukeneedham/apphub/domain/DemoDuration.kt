package com.lukeneedham.apphub.domain

/** The length of a clip as people read it: `0:07`, `1:05`. */
object DemoDuration {
    fun format(millis: Long): String = formatSeconds((millis.coerceAtLeast(0) / 1000).toInt())

    fun formatSeconds(seconds: Int): String {
        val s = seconds.coerceAtLeast(0)
        return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
    }
}
