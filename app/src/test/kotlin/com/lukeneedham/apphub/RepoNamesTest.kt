package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.RepoNames
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RepoNamesTest {
    @Test
    fun anOwnerAndANameAreValid() {
        assertTrue(RepoNames.isValid("LukeNeedham/LyricTutor"))
        assertTrue(RepoNames.isValid("a-b_c/d.e-f"))
    }

    @Test
    fun anythingElseIsNot() {
        assertFalse(RepoNames.isValid(""))
        assertFalse(RepoNames.isValid("noslash"))
        assertFalse(RepoNames.isValid("a/b/c"))
        assertFalse(RepoNames.isValid("../x"))
        assertFalse(RepoNames.isValid("a/.hidden"))
        assertFalse(RepoNames.isValid("a/b c"))
        assertFalse(RepoNames.isValid("a/b\n"))
    }
}
