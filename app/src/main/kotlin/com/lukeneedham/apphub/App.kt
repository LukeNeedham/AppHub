package com.lukeneedham.apphub

import android.app.Application
import com.lukeneedham.apphub.data.AppIconPreloader
import com.lukeneedham.apphub.di.KoinQualifier
import com.lukeneedham.apphub.domain.PullRequestSource
import com.lukeneedham.apphub.domain.WishlistCache
import com.lukeneedham.apphub.domain.WishlistRequestKicker
import com.lukeneedham.apphub.domain.WishlistRequestRunner
import com.lukeneedham.apphub.domain.WishlistSource
import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.core.qualifier.named
import com.lukeneedham.apphub.di.KoinModules
import com.lukeneedham.common.DebugKit
import com.lukeneedham.common.DebugKitConfig
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class App : Application(), WishlistRequestKicker {
    /** Set once Koin is started; a request that comes in before that is found by the run at the end of [onCreate]. */
    @Volatile
    private var wishlistRunner: WishlistRequestRunner? = null

    override fun kick() {
        wishlistRunner?.start()
    }

    override fun onCreate() {
        super.onCreate()
        DebugKit.init(DebugKitConfig(enabled = BuildConfig.DEBUG))
        val koin = startKoin {
            androidContext(this@App)
            modules(KoinModules.modules)
        }.koin
        // The wishlist requests that the apps handed over and that are still waiting (no signal before, a token that was missing) are tried now
        wishlistRunner = koin.get<WishlistRequestRunner>().also { it.start() }
        // The icon of every app is loaded and cached, so none pops in when it is first drawn
        koin.get<CoroutineScope>(named(KoinQualifier.APPLICATION_SCOPE)).launch {
            try {
                koin.get<AppIconPreloader>().run()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not preload the app icons", e)
            }
        }
        // Every wishlist is loaded in the background, so the wishlist pages open with data already
        koin.get<CoroutineScope>(named(KoinQualifier.APPLICATION_SCOPE)).launch {
            try {
                koin.get<WishlistCache>().refreshAll(koin.get<PullRequestSource>(), koin.get<WishlistSource>())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e("Could not preload the wishlists", e)
            }
        }
    }
}
