package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.NotesAccess
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotesAccessTest {
    private val own = "com.lukeneedham.apphub"

    @Test
    fun appHubItselfIsAllowed() = assertTrue(NotesAccess.isAllowed(own, null, own))

    @Test
    fun anAppInstalledByAppHubIsAllowed() = assertTrue(NotesAccess.isAllowed("com.lukeneedham.bar", own, own))

    @Test
    fun anAppInstalledByAnotherInstallerIsRefused() = assertFalse(NotesAccess.isAllowed("com.evil", "com.android.vending", own))

    @Test
    fun anAppWithNoKnownInstallerIsRefused() = assertFalse(NotesAccess.isAllowed("com.evil", null, own))

    @Test
    fun aLookalikeInstallerIsRefused() = assertFalse(NotesAccess.isAllowed("com.evil", "$own.fake", own))

    @Test
    fun aUidWithNoPackageIsRefused() = assertFalse(NotesAccess.isUidAllowed(emptyList(), { own }, own))

    @Test
    fun everyPackageOfASharedUidMustPass() {
        val installers = mapOf("a" to own, "b" to "store")
        assertTrue(NotesAccess.isUidAllowed(listOf("a"), installers::get, own))
        assertFalse(NotesAccess.isUidAllowed(listOf("a", "b"), installers::get, own))
    }
}
