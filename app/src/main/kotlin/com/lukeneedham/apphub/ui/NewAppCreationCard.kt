package com.lukeneedham.apphub.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.domain.NewAppCreation
import com.lukeneedham.apphub.domain.NewAppProgress
import com.lukeneedham.apphub.domain.NewAppStack
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * What the page of a project on Home shows while the project is being created, or when that failed: where it has got to, the error and a
 * button to try again, and a button to the page with its progress. The repo may not exist yet.
 */
@Composable
internal fun NewAppCreationCard(creation: NewAppCreation, onRetry: () -> Unit, onOpenProgress: () -> Unit) {
    val colors = AppTheme.current.colors
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(creation.name, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold))
            when {
                creation.isFailed -> {
                    Text(
                        creation.error ?: "The run that sets the project up failed.",
                        style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
                        color = colors.status.failed,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = onRetry, shape = CircleShape) { Text("Try again") }
                        OutlinedButton(onClick = onOpenProgress, shape = CircleShape) { Text("See progress") }
                    }
                }
                creation.isDone -> {
                    Text(
                        "Created. Waiting for it to show in the list of apps…",
                        style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
                        color = colors.status.installed,
                    )
                    OutlinedButton(onClick = onOpenProgress, shape = CircleShape) { Text("See progress") }
                }
                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.status.building)
                        Text("Creating the project…", style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp), fontWeight = FontWeight.Medium)
                    }
                    OutlinedButton(onClick = onOpenProgress, shape = CircleShape) { Text("See progress") }
                }
            }
        }
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        NewAppCreationCard(NewAppCreation("LyricTutor", NewAppStack.Kmp, false, NewAppProgress.Waiting), onRetry = {}, onOpenProgress = {})
    }
}

@Preview
@Composable
private fun PreviewFailed() {
    AppTheme {
        NewAppCreationCard(
            NewAppCreation("LyricTutor", NewAppStack.Kmp, false, NewAppProgress.Starting, error = "The repo was created, but its setup could not be started."),
            onRetry = {},
            onOpenProgress = {},
        )
    }
}
