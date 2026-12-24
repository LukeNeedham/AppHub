package com.lukeneedham.apphub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.ui.theme.AppTheme

/** What the icon row shows in place of the icons when a search finds no project: the text, centred in the space of the row. */
@Composable
internal fun NoResults(modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(
            "No results",
            style = TextStyle(
                fontFamily = AppTheme.current.typefaces.body,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Medium,
                color = AppTheme.current.colors.text.secondary,
            ),
        )
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        NoResults(Modifier.fillMaxWidth().height(68.dp).background(AppTheme.current.colors.background))
    }
}

/** In a tall space the text is centred vertically as well. */
@Preview
@Composable
private fun PreviewTall() {
    AppTheme {
        NoResults(Modifier.fillMaxSize().background(AppTheme.current.colors.background))
    }
}
