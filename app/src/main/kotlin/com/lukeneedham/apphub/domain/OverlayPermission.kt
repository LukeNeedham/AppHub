package com.lukeneedham.apphub.domain

/**
 * The permission to draw over other apps. Holding it is what lets Android start AppHub's screens from the background: the page that asks to
 * install a download that finished while AppHub was closed, and AppHub itself after it updated itself.
 */
interface OverlayPermission {
    val isGranted: Boolean

    /** Opens the system screen where the user allows it. */
    fun request()
}
