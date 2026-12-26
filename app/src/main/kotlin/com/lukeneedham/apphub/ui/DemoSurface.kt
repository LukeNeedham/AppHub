package com.lukeneedham.apphub.ui

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.lukeneedham.apphub.ui.theme.AppTheme

/** The picture of a [player]: Media3's `PlayerView` without its own controls, the clip fitted inside on black. In a preview it is a black box. */
@Composable
internal fun DemoSurface(player: Player?, modifier: Modifier = Modifier) {
    if (LocalInspectionMode.current) {
        Box(modifier.background(Color.Black))
        return
    }
    AndroidView(
        factory = { context ->
            PlayerView(context).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                setBackgroundColor(AndroidColor.BLACK)
            }
        },
        update = { it.player = player },
        onRelease = { it.player = null },
        modifier = modifier,
    )
}

@Preview
@Composable
private fun Preview() {
    AppTheme { DemoSurface(player = null, modifier = Modifier.fillMaxSize()) }
}
