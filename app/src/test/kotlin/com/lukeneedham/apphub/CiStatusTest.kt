package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.CiStatus
import com.lukeneedham.apphub.domain.checkRunOf
import com.lukeneedham.apphub.domain.ciStatusOf
import com.lukeneedham.apphub.domain.commitStatusOf
import org.junit.Assert.assertEquals
import org.junit.Test

class CiStatusTest {
    @Test
    fun noChecksPass() = assertEquals(CiStatus.Passed, ciStatusOf(emptyList()))

    @Test
    fun successAndSkippedPass() {
        val checks = listOf(checkRunOf("a", "completed", "success"), checkRunOf("b", "completed", "skipped"), commitStatusOf("c", "success"))
        assertEquals(CiStatus.Passed, ciStatusOf(checks))
    }

    @Test
    fun anUnfinishedCheckIsRunning() {
        val checks = listOf(checkRunOf("a", "completed", "success"), checkRunOf("b", "in_progress", null), commitStatusOf("c", "pending"))
        assertEquals(CiStatus.Running(1, 3), ciStatusOf(checks))
    }

    @Test
    fun aFailureShowsAtOnceEvenWhileOthersRun() {
        val checks = listOf(checkRunOf("a", "completed", "failure"), checkRunOf("b", "queued", null))
        assertEquals(CiStatus.Failed(listOf("a")), ciStatusOf(checks))
    }

    @Test
    fun cancelledAndErroredFail() {
        val checks = listOf(checkRunOf("a", "completed", "cancelled"), commitStatusOf("c", "error"))
        assertEquals(CiStatus.Failed(listOf("a", "c")), ciStatusOf(checks))
    }
}
