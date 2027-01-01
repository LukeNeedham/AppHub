package com.lukeneedham.apphub.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.DemoDuration
import com.lukeneedham.apphub.domain.PullRequestDemo
import com.lukeneedham.apphub.ui.theme.AppTheme

/** One demo in the list: its title and, under it, its length. Tapping it puts the demo in the player; the one in the player is [selected]. */
@Composable
internal fun DemoListItem(clip: PullRequestDemo, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.current.colors
    val font = AppTheme.current.typefaces.body
    val shape = RoundedCornerShape(12.dp)
    Surface(
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp).clip(shape).clickable(onClickLabel = stringResource(R.string.demos_play, clip.title), role = Role.Button, onClick = onClick),
        shape = shape,
        color = if (selected) colors.accent.background.copy(alpha = 0.12f) else colors.card,
        border = BorderStroke(1.dp, if (selected) colors.accent.background else colors.border),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                clip.title,
                style = TextStyle(fontFamily = font, fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp),
                color = colors.text.primary,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
            clip.durationSeconds?.let {
                Text(
                    DemoDuration.formatSeconds(it),
                    style = TextStyle(fontFamily = font, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
                    color = colors.text.secondary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme { DemoListItem(PullRequestDemo("FavouritesTest.addFlag", "Add a flag to the favourites", "https://example.com/a.mp4", 21), selected = false, onClick = {}) }
}

@Preview
@Composable
private fun PreviewSelected() {
    AppTheme { DemoListItem(PullRequestDemo("FavouritesTest.addFlag", "Add a flag to the favourites", "https://example.com/a.mp4", 21), selected = true, onClick = {}) }
}

@Preview
@Composable
private fun PreviewLongTitle() {
    AppTheme {
        DemoListItem(
            PullRequestDemo(
                "SettingsPageTest.changingTheLanguage",
                "Change the language while the download of the flag pack is still running and check that the download carries on in the new language",
                "https://example.com/b.mp4",
                125,
            ),
            selected = false,
            onClick = {},
        )
    }
}

@Preview
@Composable
private fun PreviewNoLength() {
    AppTheme { DemoListItem(PullRequestDemo("", "Open the app", "https://example.com/c.mp4"), selected = false, onClick = {}) }
}
