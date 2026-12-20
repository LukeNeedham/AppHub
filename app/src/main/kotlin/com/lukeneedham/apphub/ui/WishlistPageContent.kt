package com.lukeneedham.apphub.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WishlistPageContent(
    repo: String,
    state: WishlistUiState,
    onRefresh: () -> Unit,
    onDraftTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onToggle: (WishlistItem) -> Unit,
    onStartEdit: (WishlistItem) -> Unit,
    onEditTextChange: (String) -> Unit,
    onSaveEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onAskDelete: (WishlistItem) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onBack: () -> Unit,
) {
    state.deleting?.let { deleting -> DeleteItemDialog(deleting, onConfirmDelete, onCancelDelete) }
    val background = AppTheme.current.colors.background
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
            // The new item form is pinned below the list, so Save and Discard stay just above the keyboard
            // and the list shrinks and scrolls above them
            Column(modifier = Modifier.fillMaxSize().imePadding()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(repo.substringAfter('/'), style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp))
                if (state.error != null) {
                    ErrorCard(state.error, onRetry = onRefresh)
                }
                if (!state.isLoading && state.error == null && state.items.isEmpty()) {
                    Text("Nothing on the wishlist. Add a Markdown file to the wishlist directory of the repo.")
                }
                state.items.forEach { item ->
                    val expanded = item.fileName in state.expanded
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onToggle(item) },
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
                                    val prompt = wishlistPrompt(repo, item)
                                    // The link may not fill the prompt in everywhere, so it is on the clipboard as well
                                    clipboard.setText(AnnotatedString(prompt))
                                    uriHandler.openUri(claudeSessionUrl(repo, prompt))
                                },
                                size = 36.dp,
                            )
                        }
                        if (expanded) {
                            val text = state.texts[item.fileName]
                            Column(modifier = Modifier.padding(start = 32.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                val edit = state.edit?.takeIf { it.fileName == item.fileName }
                                when {
                                    edit != null -> EditItemForm(edit, onEditTextChange, onSaveEdit, onCancelEdit)
                                    text != null -> {
                                        Text(text, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { onStartEdit(item) }) {
                                                Icon(painterResource(R.drawable.ic_edit), contentDescription = null, modifier = Modifier.size(18.dp))
                                                Text("Edit", modifier = Modifier.padding(start = 8.dp))
                                            }
                                            OutlinedButton(onClick = { onAskDelete(item) }) {
                                                Icon(painterResource(R.drawable.ic_delete), contentDescription = null, modifier = Modifier.size(18.dp))
                                                Text("Delete", modifier = Modifier.padding(start = 8.dp))
                                            }
                                        }
                                    }
                                    item.fileName in state.reading -> Text("Loading…", style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp))
                                    else -> Text(
                                        state.readErrors[item.fileName] ?: "Could not read the item",
                                        color = AppTheme.current.colors.status.failed,
                                        style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            NewItemForm(
                state.draft, onDraftTextChange, onSave, onDiscard,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            )
            }
        }
    }
}

@Composable
private fun DeleteItemDialog(
    deleting: WishlistDelete,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!deleting.isDeleting) onCancel() },
        title = { Text("Delete ${WishlistItem(deleting.fileName).title}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("This removes ${deleting.fileName} from the wishlist of the repo.")
                if (deleting.error != null) {
                    Text(deleting.error, color = AppTheme.current.colors.status.failed, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp))
                }
            }
        },
        confirmButton = { Button(onClick = onConfirm, enabled = !deleting.isDeleting) { Text(if (deleting.isDeleting) "Deleting" else "Delete") } },
        dismissButton = { TextButton(onClick = onCancel, enabled = !deleting.isDeleting) { Text("Cancel") } },
    )
}

@Composable
private fun EditItemForm(
    edit: WishlistEdit,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = edit.text,
            onValueChange = onTextChange,
            label = { Text("Text") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 6,
            enabled = !edit.isSaving,
        )
        if (edit.error != null) {
            Text(edit.error, color = AppTheme.current.colors.status.failed, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onSave, enabled = edit.canSave) { Text(if (edit.isSaving) "Saving" else "Save") }
            TextButton(onClick = onCancel, enabled = !edit.isSaving) { Text("Cancel") }
        }
    }
}

@Composable
private fun NewItemForm(
    draft: WishlistDraft,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = draft.text,
            onValueChange = onTextChange,
            label = { Text("New wishlist item") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            maxLines = 5,
            enabled = !draft.isSaving,
        )
        if (draft.error != null) {
            Text(draft.error, color = AppTheme.current.colors.status.failed, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onSave, enabled = draft.canSave) { Text(if (draft.isSaving) "Saving" else "Save") }
            OutlinedButton(onClick = onDiscard, enabled = !draft.isSaving && draft.text.isNotEmpty()) { Text("Discard") }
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
            onDraftTextChange = {},
            onSave = {},
            onDiscard = {},
            onToggle = {},
            onStartEdit = {},
            onEditTextChange = {},
            onSaveEdit = {},
            onCancelEdit = {},
            onAskDelete = {},
            onConfirmDelete = {},
            onCancelDelete = {},
            onBack = {},
        )
    }
}
