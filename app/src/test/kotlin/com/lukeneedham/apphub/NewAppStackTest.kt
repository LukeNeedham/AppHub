package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.NewAppStack
import com.lukeneedham.apphub.domain.newAppDispatchInputs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NewAppStackTest {

    @Test
    fun `the ids are the ones the workflow takes as its stack input`() {
        // `stack` of `.github/workflows/new_app.yml` in ci-workflows: options [kmp, webview, next-js, web-toy, blank]
        assertEquals(listOf("kmp", "webview", "next-js", "web-toy", "blank"), NewAppStack.entries.map { it.id })
    }

    @Test
    fun `the workflow is started with the name, the stack and resume`() {
        assertEquals(
            mapOf("name" to "MySite", "stack" to "next-js", "resume" to "true"),
            newAppDispatchInputs("MySite", NewAppStack.NextJs),
        )
        assertEquals("kmp", newAppDispatchInputs("LyricTutor", NewAppStack.Kmp).getValue("stack"))
        assertEquals("webview", newAppDispatchInputs("MyWrapper", NewAppStack.Webview).getValue("stack"))
        assertEquals("web-toy", newAppDispatchInputs("MyToy", NewAppStack.WebToy).getValue("stack"))
    }

    @Test
    fun `only an app has an Android package`() {
        assertTrue(NewAppStack.Kmp.hasAndroidPackage)
        assertTrue(NewAppStack.Webview.hasAndroidPackage)
        assertFalse(NewAppStack.NextJs.hasAndroidPackage)
        assertFalse(NewAppStack.WebToy.hasAndroidPackage)
        assertFalse(NewAppStack.Blank.hasAndroidPackage)
    }

    @Test
    fun `a website and a toy are set up on Vercel and an Android app is not`() {
        assertEquals(listOf(NewAppStack.NextJs, NewAppStack.WebToy), NewAppStack.entries.filter { it.isOnVercel })
    }

    @Test
    fun `the repo is described as an app or as a website`() {
        // As `create_repo` of `scripts/new_app.py` in ci-workflows words it
        assertEquals("LyricTutor, an Android app", NewAppStack.Kmp.repoDescription("LyricTutor"))
        assertEquals("MySite, a website", NewAppStack.NextJs.repoDescription("MySite"))
        assertEquals("MyWrapper, an Android app that wraps a web page", NewAppStack.Webview.repoDescription("MyWrapper"))
        assertEquals("MyToy, a web toy", NewAppStack.WebToy.repoDescription("MyToy"))
        assertEquals("MyNotes, a blank project", NewAppStack.Blank.repoDescription("MyNotes"))
    }

    @Test
    fun `every stack says what it is`() {
        NewAppStack.entries.forEach {
            assertTrue(it.title.isNotBlank())
            assertTrue(it.description.isNotBlank())
        }
    }
}
