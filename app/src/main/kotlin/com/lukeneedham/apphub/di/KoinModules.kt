package com.lukeneedham.apphub.di

import com.lukeneedham.apphub.data.AndroidApkInstaller
import com.lukeneedham.apphub.data.AndroidNotesStore
import com.lukeneedham.apphub.data.AppIconPreloader
import com.lukeneedham.apphub.data.AndroidDownloadNotifier
import com.lukeneedham.apphub.data.AndroidOverlayPermission
import com.lukeneedham.apphub.data.DemoTimelineLoader
import com.lukeneedham.apphub.data.ExoDemoPlayerFactory
import com.lukeneedham.apphub.data.GithubApi
import com.lukeneedham.apphub.data.GithubDemoTests
import com.lukeneedham.apphub.data.GitFeedbackCommitter
import com.lukeneedham.apphub.data.KtorFeedbackItemApi
import com.lukeneedham.apphub.data.KtorGitDataApi
import com.lukeneedham.apphub.data.KeystoreTokenStore
import com.lukeneedham.apphub.data.KtorApkDownloader
import com.lukeneedham.apphub.data.KtorCiStatusApi
import com.lukeneedham.apphub.data.KtorGithubApi
import com.lukeneedham.apphub.data.KtorMergeApi
import com.lukeneedham.apphub.data.KtorNewAppApi
import com.lukeneedham.apphub.data.KtorRemoveAppApi
import com.lukeneedham.apphub.data.MainBuildRepository
import com.lukeneedham.apphub.data.NewAppApi
import com.lukeneedham.apphub.data.NewAppRepository
import com.lukeneedham.apphub.data.PrefsDisplaySettings
import com.lukeneedham.apphub.data.PrefsInstallTracker
import com.lukeneedham.apphub.data.PrefsTestProgress
import com.lukeneedham.apphub.data.PrefsPullRequestCache
import com.lukeneedham.apphub.data.PullRequestCache
import com.lukeneedham.apphub.data.GithubAppRepoSource
import com.lukeneedham.apphub.data.NotesDatabase
import com.lukeneedham.apphub.data.ProviderNotesRepository
import com.lukeneedham.apphub.data.SqlWishlistRequestStore
import com.lukeneedham.apphub.data.PullRequestRepository
import com.lukeneedham.apphub.data.WishlistRepository
import com.lukeneedham.apphub.data.githubHttpClient
import com.lukeneedham.apphub.domain.ApkDownloader
import com.lukeneedham.apphub.domain.ApkInstaller
import com.lukeneedham.apphub.domain.DownloadNotifier
import com.lukeneedham.apphub.domain.CiStatusSource
import com.lukeneedham.apphub.domain.DemoTestSource
import com.lukeneedham.apphub.domain.DisplaySettings
import com.lukeneedham.apphub.domain.FeedbackCommitSource
import com.lukeneedham.apphub.domain.FeedbackItemChecker
import com.lukeneedham.apphub.domain.FeedbackItemSource
import com.lukeneedham.apphub.domain.FeedbackSender
import com.lukeneedham.apphub.domain.GITHUB_OWNER
import com.lukeneedham.apphub.domain.InstallTracker
import com.lukeneedham.apphub.domain.TestProgress
import com.lukeneedham.apphub.domain.MainBuildSource
import com.lukeneedham.apphub.domain.MergeSource
import com.lukeneedham.apphub.domain.NewAppCreations
import com.lukeneedham.apphub.domain.AppRepoSource
import com.lukeneedham.apphub.domain.NotesRepository
import com.lukeneedham.apphub.domain.PendingProcessor
import com.lukeneedham.apphub.domain.WishlistRequestProcessor
import com.lukeneedham.apphub.domain.WishlistRequestRunner
import com.lukeneedham.apphub.domain.WishlistRequestStore
import com.lukeneedham.apphub.domain.NotesStore
import com.lukeneedham.apphub.domain.OverlayPermission
import com.lukeneedham.apphub.domain.NewAppSource
import com.lukeneedham.apphub.domain.PullRequestSource
import com.lukeneedham.apphub.domain.RemoveAppSource
import com.lukeneedham.apphub.domain.TokenStore
import com.lukeneedham.apphub.domain.WishlistCache
import com.lukeneedham.apphub.domain.WishlistSource
import com.lukeneedham.apphub.ui.ApkDownloads
import com.lukeneedham.apphub.ui.DemoPlayerViewModel
import com.lukeneedham.apphub.ui.FeedbackNotesViewModel
import com.lukeneedham.apphub.ui.HomeViewModel
import com.lukeneedham.apphub.ui.NewAppViewModel
import com.lukeneedham.apphub.ui.PullRequestViewModel
import com.lukeneedham.apphub.ui.RemoveAppViewModel
import com.lukeneedham.apphub.ui.SendFeedbackViewModel
import com.lukeneedham.apphub.ui.SettingsViewModel
import com.lukeneedham.apphub.ui.AllWishlistsViewModel
import com.lukeneedham.apphub.ui.WishlistViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import java.time.Clock

object KoinModules {
    private val app = module {
        single { OkHttpClientFactory.create(androidContext()) }
        single<TokenStore> { KeystoreTokenStore(androidContext()) }
        single<DisplaySettings> { PrefsDisplaySettings(androidContext()) }
        single { githubHttpClient(get()) }
        single<GithubApi> { KtorGithubApi(get(), GITHUB_OWNER, get()) }
        single<TokenStore>(named(KoinQualifier.REPO_CREATION_TOKEN)) { TokenStoreFactory.repoCreation(androidContext()) }
        single<NewAppApi> { KtorNewAppApi(get(), get(), get(named(KoinQualifier.REPO_CREATION_TOKEN))) }
        single<NewAppSource> { NewAppRepository(get()) }
        single<RemoveAppSource> { KtorRemoveAppApi(get(), get()) }
        single<PullRequestCache> { PrefsPullRequestCache(androidContext()) }
        single { PullRequestRepository(get(), get()) } bind PullRequestSource::class
        single { MainBuildRepository(get(), get()) } bind MainBuildSource::class
        single<CiStatusSource> { KtorCiStatusApi(get(), get()) }
        single<MergeSource> { KtorMergeApi(get(), get()) }
        single<WishlistSource> { WishlistRepository(get()) }
        single { WishlistCache() }
        single<NotesStore> { AndroidNotesStore(androidContext()) }
        single<NotesRepository> { ProviderNotesRepository.create(get(), get()) }
        single { NotesDatabase.of(androidContext()) }
        single<WishlistRequestStore> { SqlWishlistRequestStore(get()) }
        single<AppRepoSource> { GithubAppRepoSource(get()) }
        single { WishlistRequestProcessor(get(), get(), get()) } bind PendingProcessor::class
        single { WishlistRequestRunner(get(), get(named(KoinQualifier.APPLICATION_SCOPE))) }
        viewModel { (repo: String) -> FeedbackNotesViewModel(repo, get(), get()) }
        single<FeedbackCommitSource> { GitFeedbackCommitter(KtorGitDataApi(get(), get())) }
        single<FeedbackItemSource> { KtorFeedbackItemApi(get(), get()) }
        single { FeedbackSender(get(), get(), Clock.systemUTC()) }
        single { FeedbackItemChecker(get(), get()) }
        single<DemoTestSource> { GithubDemoTests(get()) }
        single { ExoDemoPlayerFactory(androidContext(), get()) }
        single { DemoTimelineLoader(get()) }
        single { AppIconPreloader(androidContext(), get()) }
        single(named(KoinQualifier.APK_DIRECTORY)) { AppDirectories.apks(androidContext()) }
        single<ApkDownloader> { KtorApkDownloader(get(), get(named(KoinQualifier.APK_DIRECTORY))) }
        single<ApkInstaller> { AndroidApkInstaller(androidContext()) }
        single<InstallTracker> { PrefsInstallTracker(androidContext()) }
        single<TestProgress> { PrefsTestProgress(androidContext()) }
        single(named(KoinQualifier.APPLICATION_SCOPE)) { ApplicationScope.create() }
        single<OverlayPermission> { AndroidOverlayPermission(androidContext()) }
        single<DownloadNotifier> { AndroidDownloadNotifier(androidContext()) }
        single { ApkDownloads(get(), get(), get(), get(named(KoinQualifier.APPLICATION_SCOPE)), get()) }
        single { NewAppCreations(get(), get(named(KoinQualifier.APPLICATION_SCOPE))) }
        viewModelOf(::HomeViewModel)
        viewModel { (repo: String, number: Int) -> PullRequestViewModel(repo, number, get(), get(), get(), get(), get(), get(), get(), get(), get()) }
        viewModel { SettingsViewModel(get(), get(), get(named(KoinQualifier.REPO_CREATION_TOKEN)), get(), get()) }
        viewModel { (repo: String, number: Int, index: Int) -> DemoPlayerViewModel(repo, number, index, get()) }
        viewModel { (repo: String) -> WishlistViewModel(repo, get(), get()) }
        viewModel { AllWishlistsViewModel(get(), get(), get()) }
        viewModel { (repo: String) -> RemoveAppViewModel(repo, get(), get()) }
        viewModel { SendFeedbackViewModel(get(), get(), Clock.systemUTC()) }
        viewModel { NewAppViewModel(get(), get(), get(named(KoinQualifier.REPO_CREATION_TOKEN))) }
    }

    val modules: List<Module> = listOf(app)
}
