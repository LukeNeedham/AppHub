package com.lukeneedham.apphub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.DemoPlaybackState
import com.lukeneedham.apphub.ui.theme.AppTheme

/** The player before a demo is picked: a black portrait frame that says to pick one below. Nothing is downloaded for it. */
@Composable
internal fun DemoIdlePlayer(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().aspectRatio(DemoPlaybackState.defaultAspectRatio).background(Color.Black), contentAlignment = Alignment.Center) {
        Text(
            stringResource(R.string.demos_pick),
            style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp, textAlign = TextAlign.Center),
            color = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme { DemoIdlePlayer(Modifier.padding(32.dp)) }
}
