package com.lukeneedham.apphub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.WishlistItem
import com.lukeneedham.apphub.domain.claudeSessionUrl
import com.lukeneedham.apphub.domain.wishlistPrompt
import com.lukeneedham.apphub.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WishlistPageContent(
    repo: String,
    state: WishlistUiState,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
) {
    val background = AppTheme.colors.background
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    Scaffold(
        containerColor = background,
        topBar = {
            TopAppBar(
                title = { Text("Wishlist", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                },
                actions = { PageDebugButton("WishlistPage") },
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
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(repo.substringAfter('/'), style = MaterialTheme.typography.titleMedium)
                if (state.error != null) {
                    ErrorCard(state.error, onRetry = onRefresh)
                }
                if (!state.isLoading && state.error == null && state.items.isEmpty()) {
                    Text("Nothing on the wishlist. Add a Markdown file to the wishlist directory of the repo.")
                }
                state.items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(item.title, modifier = Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.bodyLarge)
                        OutlinedButton(
                            onClick = {
                                val prompt = wishlistPrompt(repo, item)
                                // The link may not fill the prompt in everywhere, so it is on the clipboard as well
                                clipboard.setText(AnnotatedString(prompt))
                                uriHandler.openUri(claudeSessionUrl(repo, prompt))
                            },
                        ) { Text("Open Claude") }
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
        WishlistPageContent(
            repo = "LukeNeedham/FlagTutor",
            state = WishlistUiState(isLoading = false, items = listOf(WishlistItem("dark-mode.md"), WishlistItem("offline-quiz.md"))),
            onRefresh = {},
            onBack = {},
        )
    }
}
