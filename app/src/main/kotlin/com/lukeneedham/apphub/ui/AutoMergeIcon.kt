package com.lukeneedham.apphub.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.ui.theme.AppTheme

/** Shown next to the title of a PR that merges itself (`"automerge": true` in its `pr.json`), as its title no longer says so. */
@Composable
fun AutoMergeIcon(size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Icon(
        painterResource(R.drawable.ic_auto_merge),
        contentDescription = "Merges automatically",
        modifier = modifier.size(size),
        tint = AppTheme.current.colors.text.secondary,
    )
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        Row { AutoMergeIcon() }
    }
}
