package com.lukeneedham.apphub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.DemoPlaybackState
import com.lukeneedham.apphub.ui.theme.AppTheme

/** What a clip shows before it is tapped: a dark frame with a play button. Nothing is downloaded until then, so a long list costs no data. */
@Composable
internal fun DemoPoster(title: String, onPlay: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.current.colors
    val playLabel = stringResource(R.string.demos_play, title)
    Box(
        modifier.fillMaxWidth().aspectRatio(DemoPlaybackState.defaultAspectRatio).background(Color.Black).clickable(onClickLabel = playLabel, role = Role.Button, onClick = onPlay),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(56.dp).clip(CircleShape).background(colors.accent.background.copy(alpha = 0.25f)).border(1.dp, colors.accent.background, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_play), contentDescription = playLabel, tint = Color.White, modifier = Modifier.size(32.dp))
        }
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme { DemoPoster("Add a flag to the favourites", onPlay = {}) }
}
