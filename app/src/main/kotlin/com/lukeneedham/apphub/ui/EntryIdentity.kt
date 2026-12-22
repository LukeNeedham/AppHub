package com.lukeneedham.apphub.ui

/** Gives the entries of the back stack an identity, so that opening a link again is a new entry with a fresh state, not the one that was there. */
object EntryIdentity {
    /** A new identity: the time it was made, which is never shown. */
    fun create(): Long = System.currentTimeMillis()
}
