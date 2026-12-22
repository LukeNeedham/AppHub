package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.DeepLink
import com.lukeneedham.apphub.domain.PullRequestLink
import com.lukeneedham.apphub.domain.appDeepLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeepLinkTest {

    @Test
    fun readsTheIdAndNumber() {
        assertEquals(PullRequestLink("flagtutor", 12), DeepLink.parse("https://www.lukeneedham.com/apphub/pr/flagtutor/12"))
        assertEquals(PullRequestLink("android-dock", 12), DeepLink.parse("https://www.lukeneedham.com/apphub/pr/android-dock/12"))
    }

    @Test
    fun toleratesATrailingSlashQueryAndFragment() {
        val expected = PullRequestLink("app-hub", 3)
        assertEquals(expected, DeepLink.parse("https://www.lukeneedham.com/apphub/pr/app-hub/3/"))
        assertEquals(expected, DeepLink.parse("https://www.lukeneedham.com/apphub/pr/app-hub/3?utm=x#top"))
        assertEquals(expected, DeepLink.parse("https://www.LukeNeedham.com/apphub/pr/app-hub/3"))
    }

    @Test
    fun linksThatAreNotPullRequestsAreIgnored() {
        assertNull(DeepLink.parse(null))
        assertNull(DeepLink.parse("http://www.lukeneedham.com/apphub/pr/flagtutor/12"))
        assertNull(DeepLink.parse("https://example.com/PR/flagtutor/12"))
        assertNull(DeepLink.parse("https://lukeneedham.com/apphub/pr/flagtutor/12"))
        assertNull(DeepLink.parse("https://evil.lukeneedham.com/apphub/pr/flagtutor/12"))
        assertNull(DeepLink.parse("https://www.lukeneedham.com/pr/flagtutor/12"))
        assertNull(DeepLink.parse("https://www.lukeneedham.com/apphub/pr/12"))
        assertNull(DeepLink.parse("https://www.lukeneedham.com/apphub/PR/flagtutor/12"))
        assertNull(DeepLink.parse("https://www.lukeneedham.com/other/pr/flagtutor/12"))
        assertNull(DeepLink.parse("https://www.lukeneedham.com/apphub/pr/flagtutor/twelve"))
        assertNull(DeepLink.parse("https://www.lukeneedham.com/apphub/pr/flagtutor/0"))
        assertNull(DeepLink.parse("https://www.lukeneedham.com/apphub/pr/flagtutor/12/extra"))
        assertNull(DeepLink.parse("https://www.lukeneedham.com"))
    }

    @Test
    fun aRepoNameIsNotAnId() {
        // Repo names have capitals, dots or underscores, which an id never has
        assertNull(DeepLink.parse("https://www.lukeneedham.com/apphub/pr/FlagTutor/12"))
        assertNull(DeepLink.parse("https://www.lukeneedham.com/apphub/pr/App.Hub_2/3"))
        assertNull(DeepLink.parse("https://www.lukeneedham.com/apphub/pr/Flag%20Tutor/12"))
    }

    @Test
    fun readsTheIdOfAnAppLink() {
        assertEquals("android-dock", DeepLink.parseAppId("https://www.lukeneedham.com/apphub/app/android-dock"))
        assertEquals("flagtutor", DeepLink.parseAppId("https://www.LukeNeedham.com/apphub/app/flagtutor/?utm=x#top"))
        assertEquals("android-dock", DeepLink.parseAppId(appDeepLink("android-dock")))
    }

    @Test
    fun linksThatAreNotAppLinksAreIgnoredByTheAppParser() {
        assertNull(DeepLink.parseAppId(null))
        assertNull(DeepLink.parseAppId("http://www.lukeneedham.com/apphub/app/flagtutor"))
        assertNull(DeepLink.parseAppId("https://www.lukeneedham.com/apphub/pr/FlagTutor/12"))
        assertNull(DeepLink.parseAppId("https://www.lukeneedham.com/apphub/app/Flag_Tutor"))
        assertNull(DeepLink.parseAppId("https://www.lukeneedham.com/apphub/app/flagtutor/extra"))
        assertNull(DeepLink.parseAppId("https://www.lukeneedham.com/apphub/app"))
        assertNull(DeepLink.parse("https://www.lukeneedham.com/apphub/app/flagtutor"))
    }

    @Test
    fun readsTheLinksUnderApplink() {
        assertEquals(PullRequestLink("flagtutor", 12), DeepLink.parse("https://www.lukeneedham.com/applink/apphub/pr/flagtutor/12"))
        assertEquals(PullRequestLink("android-dock", 3), DeepLink.parse("https://www.LukeNeedham.com/applink/apphub/pr/android-dock/3/?utm=x#top"))
        assertEquals("android-dock", DeepLink.parseAppId("https://www.lukeneedham.com/applink/apphub/app/android-dock"))
        assertEquals("https://www.lukeneedham.com/applink/apphub/app/flagtutor", appDeepLink("flagtutor"))
    }

    @Test
    fun linksOfOtherAppsUnderApplinkAreIgnored() {
        assertNull(DeepLink.parse("https://www.lukeneedham.com/applink/wallet/pr/flagtutor/12"))
        assertNull(DeepLink.parse("https://www.lukeneedham.com/applink/wallet/ticket/42"))
        assertNull(DeepLink.parse("https://www.lukeneedham.com/applink/pr/flagtutor/12"))
        assertNull(DeepLink.parse("https://www.lukeneedham.com/applink/applink/apphub/pr/flagtutor/12"))
        assertNull(DeepLink.parse("https://www.lukeneedham.com/applink/apphub/pr/flagtutor/12/extra"))
        assertNull(DeepLink.parseAppId("https://www.lukeneedham.com/applink/wallet/app/flagtutor"))
        assertNull(DeepLink.parseAppId("https://www.lukeneedham.com/applink/apphub/app/Flag_Tutor"))
        assertNull(DeepLink.parseAppId("https://www.lukeneedham.com/applink/apphub/app"))
    }
}
