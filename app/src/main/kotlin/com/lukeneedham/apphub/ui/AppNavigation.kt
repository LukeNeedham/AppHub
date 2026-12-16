package com.lukeneedham.apphub.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
        when (link) {
            is LinkTarget.PullRequest -> {
                backStack.add(Route.Home())
                backStack.add(Route.PullRequest(link.ref.repo, link.ref.number, openedAt = System.currentTimeMillis()))
            }
            // An app is a page of Home
            is LinkTarget.App -> backStack.add(Route.Home(link.repo))
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        // Slide, not fade: a new page comes in from the right, back goes the other way
        transitionSpec = {
            (slideInHorizontally(tween(SLIDE_MS)) { it } togetherWith
                slideOutHorizontally(tween(SLIDE_MS)) { -it / 3 })
        },
        popTransitionSpec = {
            (slideInHorizontally(tween(SLIDE_MS)) { -it / 3 } togetherWith
                slideOutHorizontally(tween(SLIDE_MS)) { it })
        },
        predictivePopTransitionSpec = {
            (slideInHorizontally(tween(SLIDE_MS)) { -it / 3 } togetherWith
                slideOutHorizontally(tween(SLIDE_MS)) { it })
        },
        entryProvider = { key -> routeEntryProvider(backStack, key) },
    )
}

private const val SLIDE_MS = 300

private fun routeEntryProvider(backStack: NavBackStack<NavKey>, key: NavKey): NavEntry<NavKey> {
    val route = key as Route
    return NavEntry(route) {
        Router(backStack, route)
    }
}
