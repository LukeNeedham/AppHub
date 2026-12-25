package com.lukeneedham.apphub.domain

/** Told by the provider that a request came in, so it is worked on at once. Implemented by the `Application`, because a provider is made by the system and cannot be injected. */
fun interface WishlistRequestKicker {
    fun kick()
}
