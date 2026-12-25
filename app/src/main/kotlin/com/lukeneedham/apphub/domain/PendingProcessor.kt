package com.lukeneedham.apphub.domain

/** Works on the requests that wait. */
fun interface PendingProcessor {
    /** Tries every pending request once and returns how many are still pending. */
    suspend fun processPending(): Int
}
