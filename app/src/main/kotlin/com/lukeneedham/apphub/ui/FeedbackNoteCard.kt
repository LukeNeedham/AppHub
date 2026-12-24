package com.lukeneedham.apphub.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.FeedbackComponent
import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.ui.theme.AppTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * One feedback note: a checkbox when it is open, its status, where and when it was taken, its text, and its components with their thumbnails.
 * [pullRequestLabel] is set when the list mixes the notes of several PRs (the page of an app). Text edit and delete (after a confirmation) are in the card.
 */
@Composable
internal fun FeedbackNoteCard(
    item: FeedbackNoteItem,
    pullRequestLabel: String?,
    loadImage: suspend (FeedbackNote, String) -> ByteArray?,
    onSelectedChange: (Boolean) -> Unit,
    onEdit: (String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.current.colors
    val font = AppTheme.current.typefaces.body
    val note = item.note
    var editing by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    if (editing) EditNoteDialog(note.text, onSave = { editing = false; onEdit(it) }, onDismiss = { editing = false })
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Delete note ${note.id.take(8)}?") },
            text = { Text("The note and its screenshots are removed from this device.") },
            confirmButton = { TextButton(onClick = { deleting = false; onDelete() }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text("Cancel") } },
        )
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (item.selectable) {
                    // The checkbox only draws the state: the touch target is the box with the row's padding
                    AppCheckbox(
                        item.selected,
                        Modifier.toggleable(value = item.selected, role = Role.Checkbox, onValueChange = onSelectedChange),
                    )
                }
                Text(note.id.take(8), style = TextStyle(fontFamily = font, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp))
                FeedbackStatusPill(note.status)
                Spacer(Modifier.weight(1f))
                CircleIconButton(R.drawable.ic_edit, "Edit note ${note.id.take(8)}", onClick = { editing = true }, size = 32.dp)
                CircleIconButton(R.drawable.ic_delete, "Delete note ${note.id.take(8)}", onClick = { deleting = true }, size = 32.dp)
            }
            Text(
                listOfNotNull(pullRequestLabel, "Screen ${note.route}", "Build ${note.build}", formatTime(note.createdAt)).joinToString(" · "),
                style = TextStyle(fontFamily = font, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
                color = colors.text.secondary,
            )
            Text(note.text, style = TextStyle(fontFamily = font, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp))
            val viewerImages = note.components.flatMap { component ->
                listOfNotNull(component.componentImage, component.screenImage).map { file -> FeedbackViewerImage({ loadImage(note, file) }, imageDescription(component, file), component.titleOf(file)) }
            }
            var viewerIndex by remember { mutableStateOf<Int?>(null) }
            viewerIndex?.let { FeedbackNoteImageViewer(viewerImages, it, onDismiss = { viewerIndex = null }) }
            var imageCount = 0
            note.components.forEach { component ->
                val first = imageCount
                imageCount += listOfNotNull(component.componentImage, component.screenImage).size
                ComponentRow(note, component, loadImage, onOpenImage = { offset -> viewerIndex = first + offset })
            }
        }
    }
}

@Composable
private fun ComponentRow(note: FeedbackNote, component: FeedbackComponent, loadImage: suspend (FeedbackNote, String) -> ByteArray?, onOpenImage: (Int) -> Unit) {
    val colors = AppTheme.current.colors
    val font = AppTheme.current.typefaces.body
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "${component.index}. ${component.path.joinToString(" > ")}",
            style = TextStyle(fontFamily = font, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
            color = colors.text.secondary,
        )
        val detail = listOfNotNull(component.role, component.text?.let { "\"$it\"" }).joinToString(" ")
        if (detail.isNotEmpty()) {
            Text(detail, style = TextStyle(fontFamily = font, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp), color = colors.text.secondary)
        }
        val files = listOfNotNull(component.componentImage, component.screenImage)
        if (files.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                files.forEachIndexed { offset, file ->
                    Column(Modifier.width(72.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FeedbackNoteImage(
                            load = { loadImage(note, file) },
                            description = imageDescription(component, file),
                            onClick = { onOpenImage(offset) },
                        )
                        Text(
                            component.titleOf(file),
                            style = TextStyle(fontFamily = font, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.4.sp),
                            color = colors.text.secondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private fun imageDescription(component: FeedbackComponent, file: String): String =
    if (file == component.screenImage) "Component ${component.index} on screen" else "Component ${component.index}"

@Composable
private fun EditNoteDialog(text: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var draft by remember { mutableStateOf(text) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit note") },
        text = { OutlinedTextField(value = draft, onValueChange = { draft = it }, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { TextButton(onClick = { onSave(draft) }, enabled = draft.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun formatTime(epochMillis: Long): String = SimpleDateFormat("d MMM HH:mm", Locale.getDefault()).format(Date(epochMillis))

@Preview
@Composable
private fun Preview() {
    AppTheme {
        FeedbackNoteCard(FeedbackNotesMockData.items()[1], pullRequestLabel = null, loadImage = { _, _ -> null }, onSelectedChange = {}, onEdit = {}, onDelete = {})
    }
}
