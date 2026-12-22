package com.lukeneedham.apphub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.lukeneedham.apphub.domain.LinkTarget
import com.lukeneedham.common.ui.navBackTransition
import com.lukeneedham.common.ui.navForwardTransition
import com.lukeneedham.common.ui.navPredictiveBackTransition

/**
 * Owns the back stack and the [NavDisplay]. Called only by [Root].
 *
 * @param pendingLink a link that has been opened and not yet shown; it replaces the back stack once.
 * @param onLinkShown called when [pendingLink] has been pushed, so the caller can forget it.
 */
@Composable
fun AppNavigation(pendingLink: LinkTarget?, onLinkShown: () -> Unit) {
    val backStack = rememberNavBackStack(Route.Home())

    LaunchedEffect(pendingLink) {
        val link = pendingLink ?: return@LaunchedEffect
        onLinkShown()
        // Always a fresh stack with Home at the bottom, so back goes Home; the new openedAt makes the page a new
        // entry even when the same pull request is already showing, so its ViewModel reloads
        backStack.clear()
        @Suppress("ClockInComposable") // Only an identity for the entries, it is not shown
        val openedAt = System.currentTimeMillis()
        when (link) {
            is LinkTarget.PullRequest -> {
                // Home starts on the app of the pull request, so back always returns to that app
                backStack.add(Route.Home(link.ref.repo, openedAt))
                backStack.add(Route.PullRequest(link.ref.repo, link.ref.number, openedAt = openedAt))
            }
            // An app is a page of Home
            is LinkTarget.App -> backStack.add(Route.Home(link.repo, openedAt))
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        transitionSpec = navForwardTransition(),
        popTransitionSpec = navBackTransition(),
        predictivePopTransitionSpec = navPredictiveBackTransition(),
        entryProvider = { key -> routeEntryProvider(backStack, key) },
    )
}

private fun routeEntryProvider(backStack: NavBackStack<NavKey>, key: NavKey): NavEntry<NavKey> {
    val route = key as Route
    return NavEntry(route) {
        Router(backStack, route)
    }
}
