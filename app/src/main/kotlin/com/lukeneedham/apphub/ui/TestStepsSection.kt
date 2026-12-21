package com.lukeneedham.apphub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.TestStepItem
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * The steps for a manual tester that CI wrote for the PR (`testing` of its `pr.json`), each with a checkbox. A tick is remembered by the exact
 * text of the step ([com.lukeneedham.apphub.domain.TestProgress]), so a step that changed with the PR is unticked. Draws nothing without steps.
 */
@Composable
internal fun TestStepsSection(
    steps: List<TestStepItem>,
    onStepChecked: (step: String, done: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (steps.isEmpty()) return
    val colors = AppTheme.current.colors
    val font = AppTheme.current.typefaces.body
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("How to test", style = TextStyle(fontFamily = font, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp))
        Text(
            "${steps.count { it.done }} of ${steps.size} done",
            style = TextStyle(fontFamily = font, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
            color = colors.text.secondary,
        )
        steps.forEach { step ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(value = step.done, role = Role.Checkbox, onValueChange = { onStepChecked(step.text, it) })
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                // The row is the control: the box only draws the state, level with the first line of text
                val boxColor = if (step.done) colors.status.installed else colors.text.secondary
                Box(
                    Modifier
                        .padding(top = 1.dp, end = 12.dp)
                        .size(20.dp)
                        .background(if (step.done) boxColor.copy(alpha = 0.2f) else Color.Transparent, RoundedCornerShape(4.dp))
                        .border(2.dp, boxColor, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (step.done) {
                        Icon(painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(14.dp), tint = boxColor)
                    }
                }
                Text(
                    step.text,
                    style = TextStyle(fontFamily = font, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
                    color = if (step.done) colors.text.secondary else colors.text.primary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        TestStepsSection(
            steps = listOf(
                TestStepItem("Open the app.", done = true),
                TestStepItem("Tap the circle and check that search opens.", done = false),
            ),
            onStepChecked = { _, _ -> },
        )
    }
}
