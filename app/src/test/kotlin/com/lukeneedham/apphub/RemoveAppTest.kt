package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.RepoState
import com.lukeneedham.apphub.domain.deleteRepoUrl
import com.lukeneedham.apphub.domain.removeAppDispatchInputs
import com.lukeneedham.apphub.ui.RemoveAppUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoveAppTest {

    @Test
    fun theDeletePageIsTheDangerZoneOfTheRepoSettings() {
        assertEquals("https://github.com/LukeNeedham/FlagTutor/settings#danger-zone", deleteRepoUrl("LukeNeedham/FlagTutor"))
    }

    @Test
    fun theWorkflowGetsTheNameOfTheApp() {
        assertEquals(mapOf("name" to "FlagTutor"), removeAppDispatchInputs("FlagTutor"))
    }

    @Test
    fun theCleanUpIsOfferedOnlyOnceTheRepoIsSeenToBeGone() {
        val gone = RemoveAppUiState(repo = "LukeNeedham/FlagTutor", signedIn = true, repoState = RepoState.Gone)
        assertEquals("FlagTutor", gone.name)
        assertTrue(gone.canCleanUp)
        for (state in listOf(RepoState.Checking, RepoState.Exists, RepoState.Unknown)) {
            assertFalse(state.name, gone.copy(repoState = state).canCleanUp)
        }
        assertFalse("a token is needed", gone.copy(signedIn = false).canCleanUp)
        assertFalse("not twice", gone.copy(cleanUpStarted = true).canCleanUp)
        assertFalse("not while starting", gone.copy(isStartingCleanUp = true).canCleanUp)
    }
}
