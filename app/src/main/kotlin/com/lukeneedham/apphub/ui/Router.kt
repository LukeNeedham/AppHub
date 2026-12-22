package com.lukeneedham.apphub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.lukeneedham.apphub.domain.GITHUB_OWNER
import com.lukeneedham.common.DebugKit
import com.lukeneedham.common.ui.CrashesPage
import com.lukeneedham.common.ui.DebugPage
import com.lukeneedham.common.ui.LogsPage
import com.lukeneedham.common.ui.NetworkPage

/** Calls the page of [route], with the navigation as lambdas. The only place that calls a page. */
@Composable
fun Router(backStack: NavBackStack<NavKey>, route: Route) {
    // The common actions are defined once here, never repeated in each branch
    fun navigateTo(target: Route) { backStack.add(target) }
    fun onBack() { backStack.removeLastOrNull() }

    CompositionLocalProvider(LocalCurrentRoute provides route) {
        when (route) { // exhaustive: no `else`
            is Route.Home -> HomePage(
                initialRepo = route.repo,
                onOpenPullRequest = { navigateTo(Route.PullRequest(it.repo, it.number)) },
                onOpenSettings = { navigateTo(Route.Settings) },
                onOpenWishlist = { navigateTo(Route.Wishlist(it)) },
                onOpenAllWishlists = { navigateTo(Route.AllWishlists) },
                onDeleteRepo = { navigateTo(Route.RemoveApp(it)) },
                onNewAppCreated = { name ->
                    // Home goes back to be on the new app, which is in its row at once, then the page of its progress opens over it
                    @Suppress("ClockInComposable") // Only an identity for the entry, it is not shown
                    val openedAt = System.currentTimeMillis()
                    backStack.removeLastOrNull()
                    backStack.add(Route.Home("$GITHUB_OWNER/$name", openedAt))
                    navigateTo(Route.NewAppProgress(name))
                },
                onOpenNewAppProgress = { navigateTo(Route.NewAppProgress(it)) },
            )

            is Route.NewAppProgress -> NewAppProgressPage(name = route.name, onBack = ::onBack)

            is Route.Wishlist -> WishlistPage(repo = route.repo, onBack = ::onBack)

            Route.AllWishlists -> AllWishlistsPage(onOpenWishlist = { navigateTo(Route.Wishlist(it)) }, onBack = ::onBack)

            is Route.RemoveApp -> RemoveAppPage(
                repo = route.repo,
                onBack = ::onBack,
                onOpenSettings = { navigateTo(Route.Settings) },
            )

            is Route.PullRequest -> PullRequestPage(repo = route.repo, number = route.number, onBack = ::onBack)

            Route.Settings -> SettingsPage(
                onBack = ::onBack,
                onOpenDebug = if (DebugKit.enabled) ({ navigateTo(Route.Debug) }) else null,
            )

            Route.Debug -> DebugPage(
                onBack = ::onBack,
                onOpenLogs = { navigateTo(Route.Logs) },
                onOpenCrashes = { navigateTo(Route.Crashes) },
                onOpenNetwork = { navigateTo(Route.Network) },
            )

            Route.Logs -> LogsPage(onBack = ::onBack)

            Route.Crashes -> CrashesPage(onBack = ::onBack)

            Route.Network -> NetworkPage(onBack = ::onBack)
        }
    }
}
