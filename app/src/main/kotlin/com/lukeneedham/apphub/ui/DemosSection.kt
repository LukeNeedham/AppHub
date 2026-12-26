package com.lukeneedham.apphub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.PullRequestDemo
import com.lukeneedham.apphub.domain.PullRequestDemos
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * The demo videos CI recorded for the PR (`docs/ui-tests.md` in ci-workflows), one [DemoClipCard] each, with a note while CI still records. Draws nothing
 * for a PR without demos. [media] draws the top of the card of the clip at the index: the poster or the player.
 */
@Composable
internal fun DemosSection(
    demos: PullRequestDemos,
    media: @Composable (index: Int, clip: PullRequestDemo) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (demos.isEmpty) return
    val font = AppTheme.current.typefaces.body
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.demos_title), style = TextStyle(fontFamily = font, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp))
        if (demos.recording) {
            Text(
                stringResource(R.string.demos_recording),
                style = TextStyle(fontFamily = font, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
                color = AppTheme.current.colors.status.building,
            )
        }
        // The demos are portrait: two to a row, each card as wide as it can be up to [maxCardWidth] and centered in its half of the row
        demos.clips.withIndex().chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                row.forEach { (index, clip) ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                        DemoClipCard(clip, media = { media(index, clip) }, modifier = Modifier.widthIn(max = maxCardWidth))
                    }
                }
                // A last clip alone keeps the width of one column
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private const val columns = 2

private val maxCardWidth = 220.dp

private val clips = listOf(
    PullRequestDemo("FavouritesTest.addFlag", "Add a flag to the favourites", "https://example.com/a.mp4", 21),
    PullRequestDemo("SettingsPageTest.changeTheme", "Switch to the dark theme", "https://example.com/b.mp4", 9),
    PullRequestDemo("SearchTest.findsAFlag", "Search for a flag by its country", "https://example.com/c.mp4", 38),
)

@Preview
@Composable
private fun Preview() {
    AppTheme { DemosSection(PullRequestDemos(clips.take(1)), media = { _, clip -> DemoPoster(clip.title, onPlay = {}) }) }
}

@Preview
@Composable
private fun PreviewMany() {
    AppTheme { DemosSection(PullRequestDemos(clips), media = { _, clip -> DemoPoster(clip.title, onPlay = {}) }) }
}

@Preview
@Composable
private fun PreviewRecording() {
    AppTheme { DemosSection(PullRequestDemos(recording = true), media = { _, _ -> }) }
}

@Preview
@Composable
private fun PreviewRecordingWithClips() {
    AppTheme { DemosSection(PullRequestDemos(clips.take(1), recording = true), media = { _, clip -> DemoPoster(clip.title, onPlay = {}) }) }
}

@Preview
@Composable
private fun PreviewFailedToLoad() {
    AppTheme {
        DemosSection(PullRequestDemos(clips.take(2)), media = { _, _ ->
            DemoVideoContent(
                com.lukeneedham.apphub.domain.DemoPlaybackState().failed(com.lukeneedham.apphub.domain.DemoFailure.NotFound),
                surface = {}, onPlayPause = {}, onSeek = {}, onRetry = {}, onFullScreen = null,
            )
        })
    }
}
