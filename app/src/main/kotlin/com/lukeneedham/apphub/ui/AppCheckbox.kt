package com.lukeneedham.apphub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * The checkbox of the app: a border and a translucent fill in a colour of the theme, never a solid block (`docs/style-guide.md`), with a tick when [checked].
 * It only draws the state, so whatever holds it (a row with `toggleable`) is the control and gives the touch target. Every checkbox of the app uses it.
 */
@Composable
internal fun AppCheckbox(checked: Boolean, modifier: Modifier = Modifier) {
    val colors = AppTheme.current.colors
    val color = if (checked) colors.status.installed else colors.text.secondary
    Box(
        modifier
            .size(20.dp)
            .background(if (checked) color.copy(alpha = 0.2f) else Color.Transparent, RoundedCornerShape(4.dp))
            .border(2.dp, color, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(14.dp), tint = color)
        }
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            AppCheckbox(checked = false)
            AppCheckbox(checked = true)
        }
    }
}
