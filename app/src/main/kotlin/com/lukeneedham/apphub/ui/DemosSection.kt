package com.lukeneedham.apphub.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.DemoBounds
import com.lukeneedham.apphub.domain.DemoHighlightSpan
import com.lukeneedham.apphub.domain.DemoStep
import com.lukeneedham.apphub.domain.DemoStepKind
import com.lukeneedham.apphub.domain.DemoTimeline
import com.lukeneedham.apphub.domain.DemoFailure
import com.lukeneedham.apphub.domain.DemoPlaybackState
import com.lukeneedham.apphub.domain.PullRequestDemo
import com.lukeneedham.apphub.domain.PullRequestDemos
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * The demo videos CI recorded for the PR (`docs/ui-tests.md` in ci-workflows): one player across the page, under it the demos in a row that scrolls
 * sideways, all as tall as the tallest. Only one demo can be watched at a time, so tapping one in the row ([onSelect]) puts it in the player. [selectedIndex] is the demo in
 * the player (the first one until another is picked), and [player] draws the player of that clip into the space it is given. Draws nothing for a PR without demos, and
 * says so while CI still records.
 */
@Composable
internal fun DemosSection(
    demos: PullRequestDemos,
    selectedIndex: Int,
    onSelect: (index: Int) -> Unit,
    player: @Composable (clip: PullRequestDemo, modifier: Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (demos.isEmpty) return
    val font = AppTheme.current.typefaces.body
    val selected = demos.clips.getOrNull(selectedIndex)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (demos.recording) {
            Text(
                stringResource(R.string.demos_recording),
                style = TextStyle(fontFamily = font, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
                color = AppTheme.current.colors.status.building,
            )
        }
        if (demos.clips.isNotEmpty()) {
            // The player with its steps across the page, under it the demos to pick from
            if (selected != null) player(selected, Modifier)
            // A plain row, not a lazy one: every item is measured, so the height never changes as the row scrolls
            Row(Modifier.horizontalScroll(rememberScrollState()).height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                demos.clips.forEachIndexed { index, clip ->
                    DemoListItem(clip, selected = index == selectedIndex, onClick = { onSelect(index) }, modifier = Modifier.width(160.dp).fillMaxHeight())
                }
            }
        }
    }
}

private val timeline = DemoTimeline(
    test = "FavouritesTest.addFlag", title = "Add a flag to the favourites", videoWidth = 720, videoHeight = 1560, durationMillis = 21_000,
    steps = listOf(
        DemoStep(1_000, 7_000, DemoStepKind.Tap, "Tap: France flag card", "FlagListPage.flagCard.fr", DemoBounds(0.05f, 0.31f, 0.95f, 0.42f), DemoHighlightSpan(1_000, 2_000)),
        DemoStep(7_000, 21_000, DemoStepKind.Assert, "See: Favourite button"),
    ),
)

private val clips = listOf(
    PullRequestDemo("FavouritesTest.addFlag", "Add a flag to the favourites", "https://example.com/a.mp4", 21),
    PullRequestDemo("SettingsPageTest.changeTheme", "Switch to the dark theme", "https://example.com/b.mp4", 9),
    PullRequestDemo("SearchTest.findsAFlag", "Search for a flag by its country while the list is still loading", "https://example.com/c.mp4", 38),
)

private val playing: @Composable (PullRequestDemo, Modifier) -> Unit = { _, modifier ->
    DemoInlinePlayer(
        DemoPlaybackState(DemoPlaybackState.Status.Ready, isPlaying = true, positionMillis = 6_000, durationMillis = 21_000),
        timeline = timeline,
        surface = {}, onPlayPause = {}, onSeek = {}, onRetry = {}, onFullScreen = {}, onOpenTest = {},
        modifier = modifier,
    )
}

@Preview
@Composable
private fun Preview() {
    AppTheme { DemosSection(PullRequestDemos(clips), selectedIndex = 0, onSelect = {}, player = playing) }
}

@Preview
@Composable
private fun PreviewPlaying() {
    AppTheme { DemosSection(PullRequestDemos(clips), selectedIndex = 1, onSelect = {}, player = playing) }
}

@Preview
@Composable
private fun PreviewOneClip() {
    AppTheme { DemosSection(PullRequestDemos(clips.take(1)), selectedIndex = 0, onSelect = {}, player = playing) }
}

@Preview
@Composable
private fun PreviewRecording() {
    AppTheme { DemosSection(PullRequestDemos(recording = true), selectedIndex = 0, onSelect = {}, player = playing) }
}

@Preview
@Composable
private fun PreviewRecordingWithClips() {
    AppTheme { DemosSection(PullRequestDemos(clips.take(1), recording = true), selectedIndex = 0, onSelect = {}, player = playing) }
}

@Preview
@Composable
private fun PreviewFailedToLoad() {
    AppTheme {
        DemosSection(PullRequestDemos(clips.take(2)), selectedIndex = 0, onSelect = {}, player = { _, modifier ->
            DemoInlinePlayer(
                DemoPlaybackState().failed(DemoFailure.NotFound),
                timeline = null,
                surface = {}, onPlayPause = {}, onSeek = {}, onRetry = {}, onFullScreen = {}, onOpenTest = {},
                modifier = modifier,
            )
        })
    }
}
