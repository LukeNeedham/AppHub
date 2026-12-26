package com.lukeneedham.apphub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.DemoFailure
import com.lukeneedham.apphub.ui.theme.AppTheme

/** Says why a clip did not play, with *Retry* unless the file is gone for good ([DemoFailure.NotFound] can only be tried again, in case it was a hiccup). */
@Composable
internal fun DemoErrorView(failure: DemoFailure, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.current.colors
    Column(modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(if (failure == DemoFailure.NotFound) R.string.demos_not_found else R.string.demos_failed),
            style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp, textAlign = TextAlign.Center),
            color = colors.status.failed,
        )
        OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.demos_retry)) }
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme { DemoErrorView(DemoFailure.Other, onRetry = {}) }
}

@Preview
@Composable
private fun PreviewNotFound() {
    AppTheme { DemoErrorView(DemoFailure.NotFound, onRetry = {}) }
}
