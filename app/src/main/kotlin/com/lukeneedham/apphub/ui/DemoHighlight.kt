package com.lukeneedham.apphub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lukeneedham.apphub.domain.DemoBounds
import com.lukeneedham.apphub.domain.DemoVideoFit
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * A translucent rectangle with a border over the component a step is about. It fills the box of the player; [bounds] are fractions of the picture, which is
 * [aspectRatio] wide over high and fitted in the box. Draws nothing without [bounds], and never takes a touch.
 */
@Composable
internal fun DemoHighlight(bounds: DemoBounds?, aspectRatio: Float, modifier: Modifier = Modifier) {
    if (bounds == null) return
    val color = AppTheme.current.colors.demo.highlight
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val picture = DemoVideoFit.picture(with(density) { maxWidth.toPx() }, with(density) { maxHeight.toPx() }, aspectRatio)
        val rect = DemoVideoFit.place(bounds, picture)
        with(density) {
            Box(
                Modifier
                    .offset(rect.left.toDp(), rect.top.toDp())
                    .size(rect.width.toDp(), rect.height.toDp())
                    .background(color.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                    .border(2.dp, color.copy(alpha = 0.9f), RoundedCornerShape(6.dp)),
            )
        }
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        Box(Modifier.size(180.dp, 320.dp).background(androidx.compose.ui.graphics.Color.DarkGray)) {
            DemoHighlight(DemoBounds(0.05f, 0.31f, 0.95f, 0.42f), aspectRatio = 9f / 16f)
        }
    }
}

@Preview
@Composable
private fun PreviewLetterboxed() {
    AppTheme {
        Box(Modifier.size(320.dp, 200.dp).background(androidx.compose.ui.graphics.Color.Black)) {
            DemoHighlight(DemoBounds(0.1f, 0.1f, 0.9f, 0.2f), aspectRatio = 9f / 16f)
        }
    }
}

@Preview
@Composable
private fun PreviewNoBounds() {
    AppTheme {
        Box(Modifier.size(180.dp, 320.dp).background(androidx.compose.ui.graphics.Color.DarkGray)) {
            DemoHighlight(null, aspectRatio = 9f / 16f)
        }
    }
}
