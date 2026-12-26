package com.lukeneedham.apphub.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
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

/**
 * One demo clip as a card: the [media] on top (the poster, or the player once it was tapped), under it the title, then the length and the test that recorded it.
 */
@Composable
internal fun DemoClipCard(clip: PullRequestDemo, media: @Composable () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.current.colors
    val font = AppTheme.current.typefaces.body
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column {
            Column(Modifier.clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))) { media() }
            Column(Modifier.padding(12.dp)) {
                Text(
                    clip.title,
                    style = TextStyle(fontFamily = font, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp),
                    color = colors.text.primary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                val length = clip.durationSeconds?.let(DemoDuration::formatSeconds)
                val meta = if (length != null && clip.test.isNotEmpty()) stringResource(R.string.demos_clip_meta, length, clip.test) else length ?: clip.test
                if (meta.isNotEmpty()) {
                    Text(
                        meta,
                        style = TextStyle(fontFamily = font, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
                        color = colors.text.secondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        DemoClipCard(PullRequestDemo("FavouritesTest.addFlag", "Add a flag to the favourites", "https://example.com/a.mp4", 21), media = { DemoPoster("Add", onPlay = {}) })
    }
}

@Preview
@Composable
private fun PreviewLongTitle() {
    AppTheme {
        DemoClipCard(
            PullRequestDemo(
                "SettingsPageTest.changingTheLanguageWhileTheDownloadOfTheFlagPackIsStillRunningKeepsTheDownload",
                "Change the language while the download of the flag pack is still running and check that the download carries on in the new language",
                "https://example.com/b.mp4",
                125,
            ),
            media = { DemoPoster("Change", onPlay = {}) },
        )
    }
}

@Preview
@Composable
private fun PreviewNoLength() {
    AppTheme { DemoClipCard(PullRequestDemo("", "Open the app", "https://example.com/c.mp4"), media = { DemoPoster("Open", onPlay = {}) }) }
}
