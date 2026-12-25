package com.lukeneedham.apphub.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.domain.FeedbackStatus
import com.lukeneedham.apphub.ui.theme.AppTheme

/** One tab for each status of a note, with how many notes it holds; the [selected] one is lit. Tapping a tab asks for that status. */
@Composable
internal fun FeedbackStatusTabs(
    selected: FeedbackStatus,
    counts: Map<FeedbackStatus, Int>,
    onSelect: (FeedbackStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.current.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FeedbackStatus.entries.forEach { status ->
            val isSelected = status == selected
            val shape = RoundedCornerShape(12.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(if (isSelected) colors.accent.background.copy(alpha = 0.18f) else androidx.compose.ui.graphics.Color.Transparent)
                    .border(BorderStroke(1.dp, if (isSelected) colors.accent.background else colors.border), shape)
                    .clickable(role = Role.Tab) { onSelect(status) }
                    .semantics { this.selected = isSelected }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "${status.name} ${counts[status] ?: 0}",
                    style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp),
                    color = if (isSelected) colors.text.primary else colors.text.secondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun Wrapped(selected: FeedbackStatus, counts: Map<FeedbackStatus, Int>) {
    AppTheme { Box(Modifier.padding(16.dp)) { FeedbackStatusTabs(selected, counts, onSelect = {}) } }
}

@Preview
@Composable
private fun Preview() = Wrapped(FeedbackStatus.Open, mapOf(FeedbackStatus.Open to 2, FeedbackStatus.Sent to 1, FeedbackStatus.Done to 12))

@Preview
@Composable
private fun PreviewDone() = Wrapped(FeedbackStatus.Done, mapOf(FeedbackStatus.Open to 0, FeedbackStatus.Sent to 0, FeedbackStatus.Done to 12))

@Preview
@Composable
private fun PreviewEmpty() = Wrapped(FeedbackStatus.Sent, emptyMap())
