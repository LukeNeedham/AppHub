package com.lukeneedham.apphub

import com.lukeneedham.apphub.data.GithubApi
import com.lukeneedham.apphub.data.GithubDemoTests
import com.lukeneedham.apphub.domain.DemoTestLocator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.lang.reflect.Proxy

class DemoTestLocatorTest {

    private val paths = listOf(
        "app/src/main/kotlin/x/FavouritesFlowTest.kt",
        "app/src/androidInstrumentedTest/kotlin/x/uitest/FavouritesFlowTest.kt",
        "app/src/androidInstrumentedTest/kotlin/x/uitest/OtherTest.kt",
    )

    @Test
    fun theFileOfTheClassIsFoundPreferringTheInstrumentedSources() {
        assertEquals("app/src/androidInstrumentedTest/kotlin/x/uitest/FavouritesFlowTest.kt", DemoTestLocator.pathOf(paths, "FavouritesFlowTest.addFlag"))
        assertEquals("app/src/androidInstrumentedTest/kotlin/x/uitest/OtherTest.kt", DemoTestLocator.pathOf(paths, "OtherTest.run"))
        assertNull(DemoTestLocator.pathOf(paths, "MissingTest.run"))
        assertNull(DemoTestLocator.pathOf(listOf("a/NotFavouritesFlowTest.kt"), "FavouritesFlowTest.run"))
    }

    @Test
    fun theLineOfTheMethodIsFound() {
        val source = "class A {\n    @Test\n    fun other() {}\n\n    @Test\n    fun `addFlag`() {\n    }\n}"
        assertEquals(6, DemoTestLocator.lineOf(source, "A.addFlag"))
        assertNull(DemoTestLocator.lineOf(source, "A.missing"))
        assertNull(DemoTestLocator.lineOf(source, "A"))
        assertEquals(3, DemoTestLocator.lineOf(source, "A.other"))
    }

    @Test
    fun theUrlPointsAtTheFileOnTheBranchAtTheLine() {
        assertEquals("https://github.com/o/app/blob/claude/x/a/B.kt#L7", DemoTestLocator.urlOf("o/app", "claude/x", "a/B.kt", 7))
        assertEquals("https://github.com/o/app/blob/b/a/B.kt", DemoTestLocator.urlOf("o/app", "b", "a/B.kt", null))
        assertEquals("https://github.com/o/app/tree/b", DemoTestLocator.branchUrl("o/app", "b"))
    }

    private fun api(paths: List<String>, source: String?, fails: Boolean = false): GithubApi =
        Proxy.newProxyInstance(javaClass.classLoader, arrayOf(GithubApi::class.java)) { _, method, _ ->
            if (fails) throw java.io.IOException("offline")
            when (method.name) {
                "filePaths" -> paths
                "fileOnBranch" -> source
                else -> error("unexpected ${method.name}")
            }
        } as GithubApi

    @Test
    fun theTestIsLookedUpOnTheBranch() = runTest {
        val tests = GithubDemoTests(api(paths, "x\nfun addFlag() {}"))
        assertEquals(
            "https://github.com/o/app/blob/claude/x/app/src/androidInstrumentedTest/kotlin/x/uitest/FavouritesFlowTest.kt#L2",
            tests.urlOf("o/app", "claude/x", "FavouritesFlowTest.addFlag"),
        )
    }

    @Test
    fun aTestThatIsNotFoundOrALookupThatFailsLandsOnTheBranch() = runTest {
        assertEquals("https://github.com/o/app/tree/b", GithubDemoTests(api(paths, null)).urlOf("o/app", "b", "MissingTest.run"))
        assertEquals("https://github.com/o/app/tree/b", GithubDemoTests(api(paths, null, fails = true)).urlOf("o/app", "b", "FavouritesFlowTest.addFlag"))
    }
}
