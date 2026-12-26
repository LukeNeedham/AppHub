package com.lukeneedham.apphub.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * The link to the UI test of the demo in the player. At first it says only *View test*; tapping that shows the name of the test (`Class.method`), and
 * tapping the name opens the test on GitHub ([onOpen]). A new demo ([test] changed) starts closed again.
 */
@Composable
internal fun DemoTestLink(test: String, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    if (test.isEmpty()) return
    var shown by remember(test) { mutableStateOf(false) }
    val colors = AppTheme.current.colors
    val style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp, textDecoration = TextDecoration.Underline)
    Row(
        modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = if (shown) onOpen else ({ shown = true })),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (shown) test else stringResource(R.string.demos_view_test), style = style, color = colors.accent.background, modifier = Modifier.weight(1f, fill = false))
        if (shown) {
            Icon(painterResource(R.drawable.ic_open), contentDescription = stringResource(R.string.demos_open_test), tint = colors.accent.background, modifier = Modifier.padding(start = 4.dp).size(16.dp))
        }
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme { DemoTestLink("FavouritesFlowTest.addFlagToFavourites", onOpen = {}) }
}

@Preview
@Composable
private fun PreviewLongName() {
    AppTheme { DemoTestLink("SettingsPageTest.changingTheLanguageWhileTheDownloadOfTheFlagPackIsStillRunning", onOpen = {}, modifier = Modifier.width(160.dp)) }
}
