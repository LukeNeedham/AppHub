package com.lukeneedham.apphub.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.draw.rotate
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
    onAdd: () -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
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
                                style = MaterialTheme.typography.bodyLarge,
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
                                        Text(text, style = MaterialTheme.typography.bodyMedium)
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
                                    item.fileName in state.reading -> Text("Loading…", style = MaterialTheme.typography.bodySmall)
                                    else -> Text(
                                        state.readErrors[item.fileName] ?: "Could not read the item",
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                }
                val draft = state.draft
                if (draft != null) {
                    NewItemForm(draft, onTitleChange, onDescriptionChange, onSave, onCancel)
                } else {
                    CircleIconButton(icon = R.drawable.ic_add, description = "Add wishlist item", onClick = onAdd)
                }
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
                    Text(deleting.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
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
            Text(edit.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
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
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("New wishlist item", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = draft.title,
            onValueChange = onTitleChange,
            label = { Text("Title") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !draft.isSaving,
        )
        OutlinedTextField(
            value = draft.description,
            onValueChange = onDescriptionChange,
            label = { Text("What is wanted, and why") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4,
            enabled = !draft.isSaving,
        )
        if (draft.error != null) {
            Text(draft.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onSave, enabled = draft.canSave) { Text(if (draft.isSaving) "Saving" else "Add") }
            TextButton(onClick = onCancel, enabled = !draft.isSaving) { Text("Cancel") }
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
            onAdd = {},
            onTitleChange = {},
            onDescriptionChange = {},
            onSave = {},
            onCancel = {},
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
