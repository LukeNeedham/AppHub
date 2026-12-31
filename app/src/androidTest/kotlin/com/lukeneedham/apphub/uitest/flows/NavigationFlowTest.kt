package com.lukeneedham.apphub.uitest.flows

import com.lukeneedham.apphub.MainActivity
import com.lukeneedham.apphub.ui.AllWishlistsPageTags
import com.lukeneedham.apphub.ui.HomePageTags
import com.lukeneedham.apphub.ui.SettingsPageTags
import com.lukeneedham.common.uitest.ExternalTags
import com.lukeneedham.common.uitest.UiTestRule
import org.junit.Rule
import org.junit.Test

/** Moving between Home and the pages of its top bar. One test with both demos, as a fresh install asks for notifications only once. */
class NavigationFlowTest {
    @get:Rule
    val ui = UiTestRule(MainActivity::class)

    @Test
    fun opensSettingsAndWishlistsFromHome() = ui.scenario {
        // lint:ignore UIT-15: the system permission dialog has no tag
        tap(ExternalTags.withText("Allow", "Allow notifications button"))
        demo("Move between the pages") {
            tap(HomePageTags.settingsButton)
            see(SettingsPageTags.title)
            tap(SettingsPageTags.backButton)
            see(HomePageTags.wishlistsButton)
            tap(HomePageTags.wishlistsButton)
            see(AllWishlistsPageTags.title)
            tap(AllWishlistsPageTags.backButton)
            see(HomePageTags.settingsButton)
            tap(HomePageTags.settingsButton)
            see(SettingsPageTags.title)
        }
        goBack()
        demo("Open all wishlists") {
            tap(HomePageTags.wishlistsButton)
            see(AllWishlistsPageTags.title)
        }
    }
}
