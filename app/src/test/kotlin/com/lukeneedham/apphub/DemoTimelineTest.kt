package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.DemoBounds
import com.lukeneedham.apphub.domain.DemoStepKind
import com.lukeneedham.apphub.domain.DemoTimeline
import com.lukeneedham.apphub.domain.DemoTimelineReader
import com.lukeneedham.apphub.domain.DemoVideoFit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DemoTimelineTest {

    private val contract = """
        {
          "version": 1,
          "test": "FavouritesFlowTest.addFlagToFavourites",
          "demo": "Favourite a flag",
          "video": {"width": 720, "height": 1560, "durationMs": 12400},
          "steps": [
            {"startMs": 700, "endMs": 2300, "kind": "tap", "caption": "Tap: France flag card", "tag": "FlagListPage.flagCard.fr",
             "bounds": {"left": 0.05, "top": 0.31, "right": 0.95, "bottom": 0.42}},
            {"startMs": 2300, "endMs": 4100, "kind": "system", "caption": "System: Network offline"},
            {"startMs": 4100, "endMs": 12400, "kind": "future-kind", "caption": "Something new", "extra": 1}
          ]
        }
    """.trimIndent()

    private fun timeline(): DemoTimeline = DemoTimelineReader.read(contract)!!

    @Test
    fun theContractFileIsRead() {
        val t = timeline()
        assertEquals("FavouritesFlowTest.addFlagToFavourites", t.test)
        assertEquals("Favourite a flag", t.title)
        assertEquals(720, t.videoWidth)
        assertEquals(1560, t.videoHeight)
        assertEquals(12_400L, t.durationMillis)
        assertEquals(3, t.steps.size)
        val first = t.steps[0]
        assertEquals(700L, first.startMillis)
        assertEquals(2_300L, first.endMillis)
        assertEquals(DemoStepKind.Tap, first.kind)
        assertEquals("Tap: France flag card", first.caption)
        assertEquals("FlagListPage.flagCard.fr", first.tag)
        assertEquals(DemoBounds(0.05f, 0.31f, 0.95f, 0.42f), first.bounds)
        assertEquals(DemoStepKind.System, t.steps[1].kind)
        assertNull(t.steps[1].bounds)
        assertNull(t.steps[1].tag)
    }

    @Test
    fun theFileWrittenByTheRealCiScriptIsRead() {
        val text = javaClass.classLoader!!.getResource("demo_timeline_from_ci.json")!!.readText()
        val t = DemoTimelineReader.read(text)!!
        assertEquals(5, t.steps.size)
        assertEquals(7_667L, t.durationMillis)
        assertEquals(DemoStepKind.Tap, t.steps[0].kind)
        assertNotNull(t.steps[0].bounds)
        assertEquals(DemoStepKind.Assert, t.steps[1].kind)
        assertNull(t.steps[2].bounds)
        assertEquals(DemoStepKind.Note, t.steps[3].kind)
        assertEquals(DemoStepKind.Back, t.steps[4].kind)
    }

    @Test
    fun anUnknownKindIsAPlainStep() {
        assertEquals(DemoStepKind.Unknown, timeline().steps[2].kind)
        assertEquals(DemoStepKind.LongPress, DemoStepKind.of("longPress"))
        assertEquals(DemoStepKind.Assert, DemoStepKind.of("assert"))
        assertEquals(DemoStepKind.Unknown, DemoStepKind.of(null))
    }

    @Test
    fun garbageIsNoTimeline() {
        assertNull(DemoTimelineReader.read(null))
        assertNull(DemoTimelineReader.read(""))
        assertNull(DemoTimelineReader.read("<html>404: Not Found</html>"))
        assertNull(DemoTimelineReader.read("[]"))
        assertNull(DemoTimelineReader.read("""{"version":1,"steps":[]}"""))
        assertNull(DemoTimelineReader.read("""{"version":1}"""))
        assertNull(DemoTimelineReader.read("""{"steps":"nope"}"""))
    }

    @Test
    fun aStepThatCannotBeUsedIsDroppedAndTheRestKept() {
        val text = """{"steps":[
            null,
            {"startMs": 0, "endMs": 1000, "caption": "Good"},
            {"startMs": 1000, "caption": "No end"},
            {"startMs": 2000, "endMs": 1500, "caption": "Backwards"},
            {"startMs": 2000, "endMs": 3000},
            {"startMs": "x", "endMs": 3000, "caption": "Not a number"},
            {"startMs": 3000, "endMs": 4000, "caption": "Bad bounds", "bounds": {"left": 0.5, "top": 0.1, "right": 0.2, "bottom": 0.3}},
            {"startMs": 4000, "endMs": 5000, "caption": "Out of range", "bounds": {"left": 0.1, "top": 0.1, "right": 1.5, "bottom": 0.3}},
            {"startMs": 5000, "endMs": 6000, "caption": "Half bounds", "bounds": {"left": 0.1}}
        ]}"""
        val steps = DemoTimelineReader.read(text)!!.steps
        assertEquals(listOf("Good", "Bad bounds", "Out of range", "Half bounds"), steps.map { it.caption })
        assertEquals(listOf(null, null, null), steps.drop(1).map { it.bounds })
        assertNull(DemoTimelineReader.read(text)!!.videoWidth)
    }

    @Test
    fun theStepsAreSortedByStart() {
        val text = """{"steps":[{"startMs":2000,"endMs":3000,"caption":"B"},{"startMs":0,"endMs":2000,"caption":"A"}]}"""
        assertEquals(listOf("A", "B"), DemoTimelineReader.read(text)!!.steps.map { it.caption })
    }

    @Test
    fun theStepInForceIsTheOneContainingThePosition() {
        val t = timeline()
        assertNull(t.indexAt(0))
        assertNull(t.indexAt(699))
        assertEquals(0, t.indexAt(700))
        assertEquals(0, t.indexAt(2_299))
        assertEquals(1, t.indexAt(2_300))
        assertEquals(2, t.indexAt(4_100))
        assertEquals(2, t.indexAt(12_399))
        // The last frame still shows the last step
        assertEquals(2, t.indexAt(12_400))
        assertNull(t.indexAt(12_401))
        assertEquals("System: Network offline", t.stepAt(3_000)?.caption)
        assertNull(t.stepAt(100))
    }

    @Test
    fun aGapBetweenStepsHasNoStepInForce() {
        val text = """{"steps":[{"startMs":0,"endMs":1000,"caption":"A"},{"startMs":2000,"endMs":3000,"caption":"B"}]}"""
        val t = DemoTimelineReader.read(text)!!
        assertEquals(0, t.indexAt(999))
        assertNull(t.indexAt(1_000))
        assertNull(t.indexAt(1_999))
        assertEquals(1, t.indexAt(2_000))
        assertEquals(1, t.indexAt(3_000))
    }

    @Test
    fun anActionIsHighlightedOnlyUpToTheMomentItIsTaken() {
        val t = timeline()
        val bounds = DemoBounds(0.05f, 0.31f, 0.95f, 0.42f)
        // The tap is at 700, closer to the start of the clip than the lead
        assertEquals(bounds, t.highlightAt(0))
        assertEquals(bounds, t.highlightAt(700))
        assertNull(t.highlightAt(701))
        // A step with no component never highlights
        assertNull(t.highlightAt(2_300))
        assertNull(t.highlightAt(3_000))
    }

    @Test
    fun theHighlightOfAnActionStartsShortlyBeforeIt() {
        val t = DemoTimelineReader.read(
            """{"steps":[
                {"startMs":0,"endMs":3000,"kind":"note","caption":"A"},
                {"startMs":3000,"endMs":4500,"kind":"tap","caption":"B","bounds":{"left":0,"top":0,"right":1,"bottom":1}}
            ]}""",
        )!!
        assertNull(t.highlightAt(3_000 - DemoTimeline.leadMillis - 1))
        assertNotNull(t.highlightAt(3_000 - DemoTimeline.leadMillis))
        assertNotNull(t.highlightAt(3_000))
        assertNull(t.highlightAt(3_001))
    }

    @Test
    fun anAssertionIsHighlightedFromItsStartUntilTheNextActionTakesOver() {
        val t = DemoTimelineReader.read(
            """{"steps":[
                {"startMs":1000,"endMs":2500,"kind":"assert","caption":"A","bounds":{"left":0,"top":0,"right":0.5,"bottom":0.5}},
                {"startMs":2500,"endMs":4000,"kind":"tap","caption":"B","bounds":{"left":0.5,"top":0.5,"right":1,"bottom":1}},
                {"startMs":4000,"endMs":6000,"kind":"assert","caption":"C","bounds":{"left":0,"top":0,"right":1,"bottom":1}}
            ]}""",
        )!!
        val first = DemoBounds(0f, 0f, 0.5f, 0.5f)
        val tap = DemoBounds(0.5f, 0.5f, 1f, 1f)
        val last = DemoBounds(0f, 0f, 1f, 1f)
        assertNull(t.highlightAt(999))
        assertEquals(first, t.highlightAt(1_000))
        assertEquals(first, t.highlightAt(2_500 - DemoTimeline.leadMillis - 1))
        assertEquals(tap, t.highlightAt(2_500 - DemoTimeline.leadMillis))
        assertEquals(tap, t.highlightAt(2_500))
        assertNull(t.highlightAt(2_501))
        assertEquals(last, t.highlightAt(4_000))
        assertEquals(last, t.highlightAt(4_000 + DemoTimeline.assertMillis - 1))
        assertNull(t.highlightAt(4_000 + DemoTimeline.assertMillis))
    }

    @Test
    fun theBoundsLandOnThePictureFittedInTheBox() {
        // A picture of 9:16 in a box twice as wide as it is high: pillar boxes left and right
        val picture = DemoVideoFit.picture(boxWidth = 400f, boxHeight = 200f, aspectRatio = 9f / 16f)
        assertEquals(112.5f, picture.width, 0.001f)
        assertEquals(200f, picture.height, 0.001f)
        assertEquals(143.75f, picture.left, 0.001f)
        assertEquals(0f, picture.top, 0.001f)
        val placed = DemoVideoFit.place(DemoBounds(0.5f, 0.25f, 1f, 0.5f), picture)
        assertEquals(143.75f + 56.25f, placed.left, 0.001f)
        assertEquals(50f, placed.top, 0.001f)
        assertEquals(56.25f, placed.width, 0.001f)
        assertEquals(50f, placed.height, 0.001f)

        // A picture exactly as the box: it fills it
        val exact = DemoVideoFit.picture(180f, 320f, 9f / 16f)
        assertEquals(180f, exact.width, 0.001f)
        assertEquals(320f, exact.height, 0.001f)
        // A box that is too tall letterboxes top and bottom
        val tall = DemoVideoFit.picture(100f, 400f, 1f)
        assertEquals(100f, tall.height, 0.001f)
        assertEquals(150f, tall.top, 0.001f)
    }
}
