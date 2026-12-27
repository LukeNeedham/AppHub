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

/**
 * Shown next to the title of the draft PR that tries a pre-release of the `common` library in the guinea-pig app (`"libraryPreview": true` in its
 * `pr.json`): an experiment, never merged. It sits beside the [AutoMergeIcon], which it never shares a PR with.
 */
@Composable
fun LibraryPreviewIcon(size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Icon(
        painterResource(R.drawable.ic_library_preview),
        contentDescription = "Tries a pre-release of the library, never merged",
        modifier = modifier.size(size),
        tint = AppTheme.current.colors.text.secondary,
    )
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        Row {
            LibraryPreviewIcon()
            LibraryPreviewIcon(size = 32.dp)
        }
    }
}
