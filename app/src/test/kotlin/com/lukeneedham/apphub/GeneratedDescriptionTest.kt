package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.ApkBuild
import com.lukeneedham.apphub.domain.GeneratedDescription
import com.lukeneedham.apphub.domain.PreviewChange
import com.lukeneedham.apphub.domain.PreviewChangeKind
import com.lukeneedham.apphub.domain.WebsitePreview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The description as `scripts/pr_description.py` of ci-workflows writes it. */
class GeneratedDescriptionTest {

    private val session = "https://claude.ai/code/session_011Hqj24o7cAXB4hME6KfJac"
    private val apk = "https://github.com/o/app/releases/download/my-branch-12-1/app-debug.apk"
    private val sha = "be7d718aaa0000000000000000000000000000ff"

    private fun description(
        build: String = """{"state":"succeeded","commit":"$sha","apk":"$apk","run":"https://github.com/o/app/actions/runs/1","time":"09/10/2026 12:56:20","previousApk":null}""",
    ) = """
        <!-- apphub-link -->
        📦 [Open in AppHub](https://www.lukeneedham.com/apphub/pr/app/12)
        <!-- /apphub-link -->

        <!-- description -->
        Does a thing.

        - with a **Commit:** line that is not the build
        <!-- /description -->

        🤖 Generated with [Claude Code](https://claude.com/claude-code)

        <!-- session -->
        $session
        <!-- /session -->

        <!-- build -->
        ### ✅ Build succeeded

        - **Commit:** [`0000000`](https://example.com)
        <!-- build-data: $build -->
        <!-- /build -->

        <!-- previews-diff -->
        ## 🖼️ Preview changes
        <!-- previews-data: [{"name":"Home · Card","kind":"new","before":null,"after":"https://x/a.png"},{"name":"Home · Row","kind":"modified","before":"https://x/b.png","after":"https://x/c.png"},{"name":"Gone","kind":"removed","before":"https://x/d.png","after":null}] -->
        <!-- /previews-diff -->

        <!-- screenshots -->
        <img src="https://x/shot.png" alt="01-Home.png">
        <!-- /screenshots -->
    """.trimIndent()

    @Test
    fun aDescriptionWithTheAppHubLinkIsGenerated() {
        assertTrue(GeneratedDescription.isGenerated(description()))
        assertTrue(!GeneratedDescription.isGenerated("📦 [Open in AppHub](x)\n\nText"))
        assertTrue(!GeneratedDescription.isGenerated(null))
    }

    @Test
    fun theTextAndTheSessionAreTheirOwnBlocks() {
        assertEquals("Does a thing.\n\n- with a **Commit:** line that is not the build", GeneratedDescription.text(description()))
        assertEquals(session, GeneratedDescription.session(description()))
    }

    @Test
    fun aProblemInPlaceOfTheTextLeavesNoTextAndNoSession() {
        val body = "<!-- apphub-link -->\n📦 x\n<!-- /apphub-link -->\n\n<!-- problem -->\n## ⚠️ cannot\n<!-- /problem -->"
        assertTrue(GeneratedDescription.isGenerated(body))
        assertNull(GeneratedDescription.text(body))
        assertNull(GeneratedDescription.session(body))
    }

    @Test
    fun aFinishedBuildIsReadFromItsData() {
        assertEquals(ApkBuild.Succeeded(apk, "be7d718", "09/10/2026 12:56:20", 5L), GeneratedDescription.build(description(), 5L))
    }

    @Test
    fun theOtherStatesOfTheBuild() {
        fun build(data: String) = GeneratedDescription.build(description(data))
        assertEquals(
            ApkBuild.InProgress("be7d718", "https://x/old.apk", "https://x/run"),
            build("""{"state":"building","commit":"$sha","apk":null,"run":"https://x/run","time":"t","previousApk":"https://x/old.apk"}"""),
        )
        assertEquals(ApkBuild.Failed("be7d718"), build("""{"state":"failed","commit":"$sha"}"""))
        assertEquals(ApkBuild.Cancelled("be7d718"), build("""{"state":"cancelled","commit":"$sha"}"""))
        assertNull(build("""{"state":"succeeded","commit":"$sha","apk":null}"""))
        assertNull(build("""{"state":"unknown"}"""))
        assertNull(build("not json"))
        assertNull(GeneratedDescription.build("no blocks at all"))
    }

    @Test
    fun anEscapedGreaterThanSignIsRead() {
        val data = """{"state":"succeeded","commit":"$sha","apk":"https://x/a\u003eb.apk"}"""
        assertEquals("https://x/a>b.apk", (GeneratedDescription.build(description(data)) as ApkBuild.Succeeded).url)
    }

    @Test
    fun theChangedPreviewsAreReadFromTheirData() {
        assertEquals(
            listOf(
                PreviewChange("Home · Card", PreviewChangeKind.New, null, "https://x/a.png"),
                PreviewChange("Home · Row", PreviewChangeKind.Modified, "https://x/b.png", "https://x/c.png"),
                PreviewChange("Gone", PreviewChangeKind.Removed, "https://x/d.png", null),
            ),
            GeneratedDescription.previewChanges(description()),
        )
        assertEquals(emptyList<PreviewChange>(), GeneratedDescription.previewChanges("<!-- previews-diff -->\nNo preview changed\n<!-- /previews-diff -->"))
    }

    @Test
    fun theScreenshotsAreNotPreviewChanges() {
        assertTrue(GeneratedDescription.previewChanges(description()).none { it.name.contains("Home.png") })
    }

    @Test
    fun aWebsitePreviewIsReadFromItsData() {
        fun site(data: String) = "<!-- web-preview-link -->\n### x\n<!-- web-data: $data -->\n<!-- /web-preview-link -->"
        assertEquals(WebsitePreview.Ready("https://x.vercel.app"), GeneratedDescription.website(site("""{"state":"ready","url":"https://x.vercel.app","vercel":null}""")))
        assertEquals(WebsitePreview.NeedsLogin("https://x.vercel.app"), GeneratedDescription.website(site("""{"state":"needs-login","url":"https://x.vercel.app","vercel":null}""")))
        assertEquals(WebsitePreview.NotReady("pending"), GeneratedDescription.website(site("""{"state":"not-ready","url":null,"vercel":"pending"}""")))
        assertNull(GeneratedDescription.website(description()))
    }

    private fun withTesting(data: String) = description() + """

        <!-- testing -->
        ### 🧪 How to test

        1. Open the app.
        2. Tap the circle.

        <!-- testing-data: $data -->
        <!-- /testing -->
    """.trimIndent()

    @Test
    fun theTestStepsAreTheHiddenListOfTheTestingBlock() {
        assertEquals(
            listOf("Open the app.", "Tap the circle."),
            GeneratedDescription.testSteps(withTesting("""["Open the app.","Tap the circle."]""")),
        )
    }

    @Test
    fun blankAndRepeatedTestStepsAreLeftOutAndTheRestIsTrimmed() {
        assertEquals(
            listOf("Open the app.", "Tap the circle."),
            GeneratedDescription.testSteps(withTesting("""[" Open the app. ","","Tap the circle.","Open the app."]""")),
        )
    }

    @Test
    fun aDescriptionWithoutATestingBlockOrWithBadDataHasNoTestSteps() {
        assertTrue(GeneratedDescription.testSteps(description()).isEmpty())
        assertTrue(GeneratedDescription.testSteps(withTesting("not json")).isEmpty())
        assertTrue(GeneratedDescription.testSteps(withTesting("""{"a":1}""")).isEmpty())
        assertTrue(GeneratedDescription.testSteps(null).isEmpty())
    }
}
