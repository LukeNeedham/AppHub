package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.NotesAccess
import com.lukeneedham.apphub.domain.NotesCaller
import com.lukeneedham.apphub.domain.NotesVerdict
import org.junit.Assert.assertEquals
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

    private val repos = mapOf("com.lukeneedham.bar" to "LukeNeedham/Bar", "com.lukeneedham.gym" to "LukeNeedham/Gym")
    private fun identify(packages: List<String>, installer: String? = own) = NotesAccess.identify(packages, { installer }, own, repos::get)

    @Test
    fun anAppIsOfTheRepoAppHubRecordedForItsPackage() =
        assertEquals(NotesVerdict.Admitted(NotesCaller.App("LukeNeedham/Bar")), identify(listOf("com.lukeneedham.bar")))

    @Test
    fun appHubItselfSeesEverything() = assertEquals(NotesVerdict.Admitted(NotesCaller.AppHub), identify(listOf(own), installer = null))

    @Test
    fun anAppThatAppHubHasNoRecordOfIsRefusedWithItsOwnReason() =
        assertEquals(NotesVerdict.UnknownRepo, identify(listOf("com.lukeneedham.old")))

    @Test
    fun anAppNotInstalledByAppHubIsRefusedBeforeItsRepoIsLookedUp() =
        assertEquals(NotesVerdict.NotInstalledByAppHub, identify(listOf("com.lukeneedham.bar"), installer = "com.android.vending"))

    @Test
    fun aSharedUidOfTwoReposIsRefused() = assertEquals(NotesVerdict.UnknownRepo, identify(listOf("com.lukeneedham.bar", "com.lukeneedham.gym")))
}
