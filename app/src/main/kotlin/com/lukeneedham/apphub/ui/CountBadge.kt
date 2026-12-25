package com.lukeneedham.apphub.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.ui.theme.AppTheme

/** A small round count (a border and a translucent fill, as the other controls), `99+` above ninety-nine. */
@Composable
internal fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    val colors = AppTheme.current.colors
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
            .clip(CircleShape)
            .background(colors.card)
            .background(colors.action.copy(alpha = 0.25f))
            .border(BorderStroke(1.dp, colors.action), CircleShape)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (count > 99) "99+" else count.toString(),
            style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold),
            color = colors.action,
        )
    }
}

@Composable
private fun Wrapped(count: Int) {
    AppTheme { Box(Modifier.padding(12.dp)) { CountBadge(count) } }
}

@Preview
@Composable
private fun Preview() = Wrapped(3)

@Preview
@Composable
private fun PreviewTwoDigits() = Wrapped(42)

@Preview
@Composable
private fun PreviewOverflow() = Wrapped(150)
