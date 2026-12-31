package com.lukeneedham.apphub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.ui.theme.AppTheme

/** Where one step of the creation of a project has got to. */
internal enum class NewAppStepState { Done, Running, Failed, Pending }

/** One step of the creation of a project. Every state's icon has the same size, so the label stays put when the state changes. */
@Composable
internal fun NewAppStepRow(label: String, state: NewAppStepState) {
    val icon = when (state) {
        NewAppStepState.Done -> R.drawable.ic_check
        NewAppStepState.Running -> R.drawable.ic_more_horiz
        NewAppStepState.Failed -> R.drawable.ic_close
        NewAppStepState.Pending -> R.drawable.ic_dot
    }
    val description = when (state) {
        NewAppStepState.Done -> R.string.new_app_step_done
        NewAppStepState.Running -> R.string.new_app_step_running
        NewAppStepState.Failed -> R.string.new_app_step_failed
        NewAppStepState.Pending -> R.string.new_app_step_pending
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(
            painterResource(icon),
            contentDescription = stringResource(description),
            modifier = Modifier.size(20.dp),
            tint = AppTheme.current.colors.text.secondary,
        )
        Text(label, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp))
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme { NewAppStepRow("Create the repo", NewAppStepState.Done) }
}

@Preview
@Composable
private fun PreviewRunning() {
    AppTheme { NewAppStepRow("Start its setup", NewAppStepState.Running) }
}

@Preview
@Composable
private fun PreviewFailed() {
    AppTheme { NewAppStepRow("Wait for the run to appear", NewAppStepState.Failed) }
}

@Preview
@Composable
private fun PreviewPending() {
    AppTheme { NewAppStepRow("Set the project up", NewAppStepState.Pending) }
}

@Preview
@Composable
private fun PreviewLongText() {
    AppTheme { NewAppStepRow("Set the project up, with a label long enough that it wraps onto a second line of the card", NewAppStepState.Running) }
}
