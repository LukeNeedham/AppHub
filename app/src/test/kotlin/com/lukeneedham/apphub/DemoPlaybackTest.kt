package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.DemoDuration
import com.lukeneedham.apphub.domain.DemoFailure
import com.lukeneedham.apphub.domain.DemoPlaybackState
import com.lukeneedham.apphub.domain.DemoUrls
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoPlaybackTest {

    @Test
    fun aClipPathBecomesARawUrlOnTheDemosBranch() {
        assertEquals(
            "https://raw.githubusercontent.com/o/app/demos/demos/7/A.b/add-a-flag.mp4",
            DemoUrls.of("o/app", "demos/7/A.b/add-a-flag.mp4"),
        )
        assertEquals("https://raw.githubusercontent.com/o/app/demos/demos/7/A.b/a%20b.mp4", DemoUrls.of("o/app", "/demos/7/A.b/a b.mp4"))
    }

    @Test
    fun onlyHttpUrlsArePlayable() {
        assertTrue(DemoUrls.isPlayable("https://x/a.mp4"))
        assertTrue(!DemoUrls.isPlayable("file:///a.mp4"))
        assertTrue(!DemoUrls.isPlayable("javascript:1"))
    }

    @Test
    fun aDurationIsWrittenAsMinutesAndSeconds() {
        assertEquals("0:07", DemoDuration.formatSeconds(7))
        assertEquals("1:05", DemoDuration.formatSeconds(65))
        assertEquals("0:00", DemoDuration.formatSeconds(-3))
        assertEquals("0:02", DemoDuration.format(2_900))
    }

    @Test
    fun aMissingClipIsAFailureOfItsOwn() {
        assertEquals(DemoFailure.NotFound, DemoFailure.of(404))
        assertEquals(DemoFailure.NotFound, DemoFailure.of(410))
        assertEquals(DemoFailure.Other, DemoFailure.of(500))
        assertEquals(DemoFailure.Other, DemoFailure.of(null))
    }

    @Test
    fun aClipThatFailedCanBeTriedAgainFromWhereItWas() {
        val failed = DemoPlaybackState(DemoPlaybackState.Status.Ready, isPlaying = true, positionMillis = 4_000, durationMillis = 10_000).failed(DemoFailure.NotFound)
        assertEquals(DemoPlaybackState.Status.Failed, failed.status)
        assertEquals(DemoFailure.NotFound, failed.failure)
        assertTrue(!failed.isPlaying)

        val retrying = failed.retrying()
        assertEquals(DemoPlaybackState.Status.Buffering, retrying.status)
        assertNull(retrying.failure)
        assertEquals(4_000, retrying.positionMillis)
    }

    @Test
    fun theProgressIsAFractionOfTheDuration() {
        assertEquals(0.25f, DemoPlaybackState(positionMillis = 2_500, durationMillis = 10_000).progress, 0.0001f)
        assertEquals(0f, DemoPlaybackState(positionMillis = 2_500, durationMillis = 0).progress, 0.0001f)
        assertEquals(1f, DemoPlaybackState(positionMillis = 20_000, durationMillis = 10_000).progress, 0.0001f)
    }

    @Test
    fun aClipIsPortraitUntilThePlayerKnowsItsShape() {
        assertEquals(9f / 16f, DemoPlaybackState().aspectRatio, 0.0001f)
        assertEquals(0.75f, DemoPlaybackState(aspectRatio = 0.75f).retrying().aspectRatio, 0.0001f)
        assertEquals(0.75f, DemoPlaybackState(aspectRatio = 0.75f).failed(DemoFailure.Other).aspectRatio, 0.0001f)
    }
}
