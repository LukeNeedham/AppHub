package com.lukeneedham.apphub.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.DemoDuration
import com.lukeneedham.apphub.domain.DemoStep
import com.lukeneedham.apphub.domain.DemoStepKind
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * The numbered steps of a demo, each with the time it starts at, beside or under the picture (nothing covers the app): the step in force ([currentIndex]) is
 * emphasised and scrolled into view, and tapping a step goes to its start ([onSeek]). The list scrolls in the height it is given and fades at the top and the
 * bottom while there is more that way. Nothing is drawn for a clip without steps.
 */
@Composable
internal fun DemoCaptions(
    steps: List<DemoStep>,
    currentIndex: Int?,
    onSeek: (positionMillis: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (steps.isEmpty()) return
    val colors = AppTheme.current.colors.demo.caption
    val font = AppTheme.current.typefaces.body
    val shape = RoundedCornerShape(8.dp)
    val scroll = rememberScrollState()
    // Where each row is in the list, to scroll to the step in force without moving the page around the list
    val rows = remember(steps) { mutableStateMapOf<Int, IntRange>() }
    LaunchedEffect(currentIndex, rows[currentIndex]) {
        val row = rows[currentIndex] ?: return@LaunchedEffect
        if (row.first < scroll.value || row.last > scroll.value + scroll.viewportSize) {
            scroll.animateScrollTo((row.first - scroll.viewportSize / 3).coerceAtLeast(0))
        }
    }
    val fade = Modifier.drawWithContent {
        drawContent()
        val height = 32.dp.toPx()
        if (scroll.canScrollBackward) {
            drawRect(Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = 0f, endY = height), size = Size(size.width, height))
        }
        if (scroll.canScrollForward) {
            drawRect(
                Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = size.height - height, endY = size.height),
                topLeft = Offset(0f, size.height - height),
                size = Size(size.width, height),
            )
        }
    }
    Column(
        modifier.fillMaxWidth().then(fade).verticalScroll(scroll).padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        steps.forEachIndexed { index, step ->
            val current = index == currentIndex
            val rowModifier = Modifier
                .fillMaxWidth()
                .onPlaced { rows[index] = it.positionInParent().y.toInt()..(it.positionInParent().y.toInt() + it.size.height) }
                .heightIn(min = 48.dp)
                .let { if (current) it.background(colors.currentBackground, shape).border(1.dp, colors.currentBorder, shape) else it }
                .clickable(onClickLabel = stringResource(R.string.demos_go_to_step, index + 1, step.caption), role = Role.Button) { onSeek(step.startMillis) }
                .padding(horizontal = 8.dp, vertical = 6.dp)
            Row(rowModifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    (index + 1).toString(),
                    style = TextStyle(fontFamily = font, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
                    color = colors.number,
                )
                Column {
                    Text(
                        step.caption,
                        style = TextStyle(
                            fontFamily = font, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp,
                            fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = if (current) colors.currentText else colors.text,
                    )
                    Text(
                        DemoDuration.format(step.startMillis),
                        style = TextStyle(fontFamily = font, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.4.sp),
                        color = colors.number,
                    )
                }
            }
        }
    }
}

private val steps = listOf(
    DemoStep(700, 2_300, DemoStepKind.Tap, "Tap: France flag card"),
    DemoStep(2_300, 4_100, DemoStepKind.System, "System: Network offline"),
    DemoStep(4_100, 6_000, DemoStepKind.Assert, "See: Favourite button"),
)

@Preview
@Composable
private fun Preview() {
    AppTheme { Column(Modifier.background(Color.Black)) { DemoCaptions(steps, currentIndex = 1, onSeek = {}) } }
}

@Preview
@Composable
private fun PreviewBeforeTheFirstStep() {
    AppTheme { Column(Modifier.background(Color.Black)) { DemoCaptions(steps, currentIndex = null, onSeek = {}) } }
}

@Preview
@Composable
private fun PreviewOneStep() {
    AppTheme { Column(Modifier.background(Color.Black)) { DemoCaptions(steps.take(1), currentIndex = 0, onSeek = {}) } }
}

@Preview
@Composable
private fun PreviewLongCaption() {
    AppTheme {
        Column(Modifier.background(Color.Black).padding(end = 120.dp)) {
            DemoCaptions(
                listOf(DemoStep(0, 1_000, DemoStepKind.Tap, "Tap: A button with a name so long that it needs several lines to be read in full")),
                currentIndex = 0, onSeek = {},
            )
        }
    }
}

@Preview
@Composable
private fun PreviewScrolling() {
    AppTheme {
        Column(Modifier.background(Color.Black)) {
            DemoCaptions(List(12) { steps[it % steps.size] }, currentIndex = 0, onSeek = {}, modifier = Modifier.height(200.dp))
        }
    }
}

@Preview
@Composable
private fun PreviewNoSteps() {
    AppTheme { Box(Modifier.background(Color.Black).size(120.dp, 24.dp)) { DemoCaptions(emptyList(), currentIndex = null, onSeek = {}) } }
}
