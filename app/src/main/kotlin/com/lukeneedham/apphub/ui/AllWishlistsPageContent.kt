package com.lukeneedham.apphub.ui

import com.lukeneedham.common.uitag.testTag
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.WishlistItem
import com.lukeneedham.apphub.domain.claudeSessionUrl
import com.lukeneedham.apphub.domain.wishlistPrompt
import com.lukeneedham.apphub.ui.theme.AppTheme
import coil3.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AllWishlistsPageContent(
    state: AllWishlistsUiState,
    onRefresh: () -> Unit,
    onToggle: (repo: String, item: WishlistItem) -> Unit,
    onOpenWishlist: (repo: String) -> Unit,
    onBack: () -> Unit,
) {
    val background = AppTheme.current.colors.background
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    Scaffold(
        containerColor = background,
        topBar = {
            TopAppBar(
                title = { Text("All wishlists", Modifier.testTag(AllWishlistsPageTags.title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag(AllWishlistsPageTags.backButton)) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                },
                actions = { PageDebugButton("AllWishlistsPage") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = background, scrolledContainerColor = background),
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.error != null) {
                    Box(Modifier.padding(horizontal = 16.dp)) { ErrorCard(state.error, onRetry = onRefresh) }
                }
                if (!state.isLoading && state.error == null && state.apps.isEmpty()) {
                    Text("Nothing on any wishlist.", modifier = Modifier.padding(horizontal = 16.dp))
                }
                state.apps.forEach { app ->
                    Row(
                        // The whole width, padding included, opens the wishlist of the app
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenWishlist(app.repo) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // The initial shows for an app with no icon, and under the icon while it loads (as on Home)
                        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                            Text(
                                app.repo.substringAfter('/').take(1).uppercase(),
                                style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp),
                                color = AppTheme.current.colors.text.secondary,
                            )
                            AsyncImage(
                                model = freshIconRequest(app.repo),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                            )
                        }
                        Text(app.repo.substringAfter('/'), style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp), fontWeight = FontWeight.Bold)
                    }
                    app.items.forEach { item ->
                        val key = wishlistKey(app.repo, item)
                        val expanded = key in state.expanded
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { onToggle(app.repo, item) },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_expand_more),
                                    contentDescription = if (expanded) "Collapse" else "Expand",
                                    modifier = Modifier.rotate(if (expanded) 180f else 0f),
                                )
                                Text(
                                    item.title,
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                                    style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium),
                                )
                                CircleIconButton(
                                    icon = R.drawable.ic_claude,
                                    description = "Start a Claude session on ${item.title}",
                                    onClick = {
                                        val prompt = wishlistPrompt(app.repo, item)
                                        // The link may not fill the prompt in everywhere, so it is on the clipboard as well
                                        clipboard.setText(AnnotatedString(prompt))
                                        uriHandler.openUri(claudeSessionUrl(app.repo, prompt))
                                    },
                                    size = 36.dp,
                                )
                            }
                            if (expanded) {
                                Text(
                                    state.texts[key] ?: "Loading…",
                                    modifier = Modifier.padding(start = 32.dp, top = 8.dp),
                                    style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        AllWishlistsPageContent(
            state = AllWishlistsUiState(
                isLoading = false,
                apps = listOf(
                    AppWishlist("LukeNeedham/FlagTutor", listOf(WishlistItem("dark-mode.md"), WishlistItem("offline-quiz.md"))),
                    AppWishlist("LukeNeedham/AppHub", listOf(WishlistItem("nav-animation.md"))),
                ),
            ),
            onRefresh = {},
            onToggle = { _, _ -> },
            onOpenWishlist = {},
            onBack = {},
        )
    }
}
