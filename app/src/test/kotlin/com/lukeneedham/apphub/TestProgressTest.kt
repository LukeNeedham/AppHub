package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.TestStepItem
import com.lukeneedham.apphub.domain.testStepItems
import com.lukeneedham.apphub.domain.testStepKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TestProgressTest {

    @Test
    fun theKeyIsTheSha256OfTheExactText() {
        // echo -n abc | sha256sum
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", testStepKey("abc"))
    }

    @Test
    fun aStepThatIsReworded_evenByOneCharacter_hasAnotherKey() {
        assertNotEquals(testStepKey("Tap the circle."), testStepKey("Tap the circle"))
        assertNotEquals(testStepKey("Tap the circle."), testStepKey("tap the circle."))
        assertEquals(testStepKey("Tap the circle."), testStepKey("Tap the circle."))
    }

    @Test
    fun onlyTheStepsWhoseKeyIsTickedAreDone() {
        val items = testStepItems(listOf("a", "b", "c"), setOf(testStepKey("b"), testStepKey("gone")))
        assertEquals(listOf(TestStepItem("a", false), TestStepItem("b", true), TestStepItem("c", false)), items)
    }
}
