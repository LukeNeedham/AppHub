package com.lukeneedham.apphub.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.tooling.preview.Preview
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.lukeneedham.apphub.domain.ApkBuild
import com.lukeneedham.apphub.domain.DownloadState
import com.lukeneedham.apphub.domain.InstallStatus
import com.lukeneedham.apphub.domain.MainApk
import com.lukeneedham.apphub.domain.MainBuildItem
import com.lukeneedham.apphub.domain.PullRequest
import com.lukeneedham.apphub.domain.WebsitePreview
import com.lukeneedham.apphub.ui.AppPageContent
import com.lukeneedham.apphub.ui.HomePageContent
import com.lukeneedham.apphub.ui.HomeUiState
import com.lukeneedham.apphub.ui.MainBuildActions
import com.lukeneedham.apphub.ui.MainLookup
import com.lukeneedham.apphub.ui.PullRequestItem
import com.lukeneedham.apphub.ui.RepoSection
import com.lukeneedham.apphub.ui.theme.AppTheme

/** Rendered by CI to docs/screenshots/HomePage.png. */
@OptIn(ExperimentalCoilApi::class)
@Preview
@Composable
private fun HomePageScreenshot() {
    val state = HomeUiState(
        isLoading = false,
        repos = listOf(
            RepoSection(
                repo = "LukeNeedham/FlagTutor",
                pullRequests = listOf(
                    PullRequestItem(
                        pr = PullRequest(
                            repo = "LukeNeedham/FlagTutor",
                            number = 12,
                            title = "Add the flag quiz",
                            author = "LukeNeedham",
                            url = "https://github.com/LukeNeedham/FlagTutor/pull/12",
                            isDraft = false,
                            apk = ApkBuild.Succeeded(
                                url = "https://github.com/LukeNeedham/FlagTutor/releases/download/quiz-12-1/app-debug.apk",
                                commit = "a1b2c3d",
                                builtAt = "23/10/2026 18:27:11",
                            ),
                            webUrl = null,
                            sessionUrl = "https://claude.ai/code/session_sample",
                        ),
                        download = DownloadState.Idle,
                        install = InstallStatus.NotInstalled,
                    ),
                ),
                mainBuild = MainBuildItem(
                    repo = "LukeNeedham/FlagTutor",
                    apk = MainApk(
                        commit = "a1b2c3d4e5f60718293a4b5c6d7e8f9012345678",
                        downloadUrl = "https://github.com/LukeNeedham/FlagTutor/releases/download/main-build/app-debug.apk",
                    ),
                    download = DownloadState.Idle,
                    install = InstallStatus.NotInstalled,
                ),
            ),
            // A website: no APK and no icon, so its pill shows the preview and its card the initial. Second, so that the pill is not below the fold of the screenshot
            RepoSection(
                repo = "LukeNeedham/PersonalWebsite",
                pullRequests = listOf(
                    PullRequestItem(
                        pr = PullRequest(
                            repo = "LukeNeedham/PersonalWebsite",
                            number = 13,
                            title = "Add the projects page",
                            author = "LukeNeedham",
                            url = "https://github.com/LukeNeedham/PersonalWebsite/pull/13",
                            isDraft = false,
                            apk = null,
                            webUrl = "https://personal-website-git-projects-lukeneedhams-projects.vercel.app",
                            website = WebsitePreview.Ready("https://personal-website-git-projects-lukeneedhams-projects.vercel.app"),
                        ),
                        download = DownloadState.Idle,
                        install = InstallStatus.Unknown,
                    ),
                ),
                productionUrl = "https://www.lukeneedham.com",
            ),
            RepoSection(
                repo = "LukeNeedham/VideoDiary",
                mainLookup = MainLookup.Done,
                pullRequests = listOf(
                    PullRequestItem(
                        pr = PullRequest(
                            repo = "LukeNeedham/VideoDiary",
                            number = 7,
                            title = "Trim a clip before saving it",
                            author = "LukeNeedham",
                            url = "https://github.com/LukeNeedham/VideoDiary/pull/7",
                            isDraft = false,
                            apk = ApkBuild.InProgress(commit = "9f8e7d6", previousUrl = null),
                            webUrl = null,
                        ),
                        download = DownloadState.Idle,
                        install = InstallStatus.Unknown,
                    ),
                ),
            ),
        ),
    )
    // Shown in place of the repo icons, which the page loads from a URL: a screenshot must never need the network.
    // A flat colour per repo, like its icon; none for the website, which has no icon (the initial shows)
    val iconPreviewHandler = AsyncImagePreviewHandler { request ->
        val url = request.data.toString()
        ColorImage(
            when {
                "PersonalWebsite" in url -> 0x00000000
                "VideoDiary" in url -> 0xFFE53935.toInt()
                else -> 0xFF1565C0.toInt()
            },
        )
    }
    // Coil shows its mock images only in inspection mode, which CI renders every screenshot in
    CompositionLocalProvider(LocalAsyncImagePreviewHandler provides iconPreviewHandler) {
        AppTheme {
            HomePageContent(
                state = state,
                initialRepo = null,
                onRefresh = {},
                onOpenSettings = {},
                onOpenAllWishlists = {},
                onDeleteRepo = {},
                newAppPage = {},
                appPage = { repo, _ ->
                    AppPageContent(
                        section = state.repos.first { it.repo == repo },
                        isLoading = false,
                        error = null,
                        onRefresh = {},
                        onDownload = {},
                        onCancelDownload = {},
                        onInstall = {},
                        onOpen = {},
                        mainBuild = MainBuildActions(download = {}, cancelDownload = {}, install = {}, open = {}),
                        onOpenPullRequest = {},
                        onOpenWishlist = {},
                        onOpenFeedbackNotes = {},
                        onOpenMore = {},
                        onRetryCreation = {},
                    )
                },
            )
        }
    }
}
