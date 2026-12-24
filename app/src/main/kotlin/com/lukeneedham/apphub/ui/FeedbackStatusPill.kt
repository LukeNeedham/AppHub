package com.lukeneedham.apphub.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.domain.FeedbackStatus
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * The status of a feedback note, as a small pill coloured by what needs the tester (`docs/status-colors.md`): Open is purple (the action colour: it
 * can be sent), Sent is blue (Claude is working on it) and Done is green.
 */
@Composable
internal fun FeedbackStatusPill(status: FeedbackStatus, modifier: Modifier = Modifier) {
    val colors = AppTheme.current.colors
    val color = when (status) {
        FeedbackStatus.Open -> colors.action
        FeedbackStatus.Sent -> colors.status.building
        FeedbackStatus.Done -> colors.status.installed
    }
    val label = when (status) {
        FeedbackStatus.Open -> "Open"
        FeedbackStatus.Sent -> "Sent"
        FeedbackStatus.Done -> "Done"
    }
    // The pale colours do not read as text on their own tint in light mode, so the text takes a darker shade (as the status bar of the PR page)
    val tone = if (isSystemInDarkTheme()) color else lerp(color, Color.Black, 0.3f)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp),
            color = tone,
        )
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FeedbackStatus.entries.forEach { FeedbackStatusPill(it) }
        }
    }
}
