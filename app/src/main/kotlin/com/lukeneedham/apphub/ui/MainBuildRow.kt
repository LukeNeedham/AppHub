package com.lukeneedham.apphub.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.domain.DownloadState
import com.lukeneedham.apphub.domain.InstallStatus
import com.lukeneedham.apphub.domain.MainApk
import com.lukeneedham.apphub.domain.MainBuildItem
import com.lukeneedham.apphub.domain.WEBSITE_STACKS
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * The row of an app's card for its build of main, or a website's production deployment. An app always has it, also while its main
 * build is being looked up, so that the card does not grow when it arrives. A website with no production URL has none.
 */
@Composable
internal fun MainBuildRow(section: RepoSection, actions: MainBuildActions) {
    val item = section.mainBuild
    val productionUrl = section.productionUrl
    if (item == null && productionUrl == null && section.stack in WEBSITE_STACKS) return
    val uriHandler = LocalUriHandler.current
    Column {
        // The build of main has a row of its own: it does not fit beside the buttons
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (item == null && productionUrl != null) "Production" else "Main",
                style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
                fontWeight = FontWeight.Medium,
                color = AppTheme.current.colors.text.secondary,
            )
            Spacer(Modifier.weight(1f))
            if (item != null) {
                StatusControl(
                    controlOf(item),
                    onDownload = { actions.download(item.repo) },
                    onCancel = { actions.cancelDownload(item.repo) },
                    onInstall = { actions.install(item.repo) },
                    onOpen = { actions.open(item.repo) },
                    onOpenRun = { item.building?.url?.let(uriHandler::openUri) },
                )
            }
            // A website has no APK: its pill opens the production deployment
            if (productionUrl != null) {
                StatusControl(
                    productionControl(AppTheme.current.colors),
                    onDownload = {},
                    onCancel = {},
                    onInstall = {},
                    onOpen = {},
                    onOpenPreview = { uriHandler.openUri(productionUrl) },
                )
            }
            if (item == null && productionUrl == null) {
                StatusControl(
                    Control(
                        when (section.mainLookup) {
                            MainLookup.Loading -> "Loading…"
                            MainLookup.Done -> "No build"
                            MainLookup.Failed -> "Not loaded"
                            MainLookup.NoToken -> "Token needed"
                        },
                        AppTheme.current.colors.status.idle,
                    ),
                    onDownload = {},
                    onCancel = {},
                    onInstall = {},
                    onOpen = {},
                )
            }
        }
        val failed = item?.download as? DownloadState.Failed
        if (failed != null) {
            Text(
                "Download failed: ${failed.message}",
                style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
                color = AppTheme.current.colors.status.failed,
                modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
            )
        }
    }
}

@Preview
@Composable
private fun Preview() = PreviewRow(RepoSection("LukeNeedham/FlagTutor", emptyList()))

@Preview
@Composable
private fun PreviewNoBuild() = PreviewRow(RepoSection("LukeNeedham/FlagTutor", emptyList(), mainLookup = MainLookup.Done))

@Preview
@Composable
private fun PreviewNoToken() = PreviewRow(RepoSection("LukeNeedham/FlagTutor", emptyList(), mainLookup = MainLookup.NoToken))

@Preview
@Composable
private fun PreviewReady() = PreviewRow(
    RepoSection(
        "LukeNeedham/FlagTutor",
        emptyList(),
        mainBuild = MainBuildItem(
            repo = "LukeNeedham/FlagTutor",
            apk = MainApk("a1b2c3d", "https://example.com/app-debug.apk"),
            download = DownloadState.Failed("No connection"),
            install = InstallStatus.NotInstalled,
        ),
    ),
)

@Composable
private fun PreviewRow(section: RepoSection) {
    AppTheme {
        MainBuildRow(section, MainBuildActions(download = {}, cancelDownload = {}, install = {}, open = {}))
    }
}
