package com.lukeneedham.apphub

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import com.lukeneedham.apphub.domain.DeepLink
import com.lukeneedham.common.logger.Logger
import com.lukeneedham.apphub.data.AppUpdatedNotification
import com.lukeneedham.apphub.data.GithubApi
import com.lukeneedham.apphub.domain.LinkTarget
import com.lukeneedham.apphub.domain.PullRequestRef
import com.lukeneedham.apphub.ui.Root

class MainActivity : ComponentActivity() {

    private val api: GithubApi by inject()

    /** A link that has been opened and not yet shown. */
    private var pendingLink by mutableStateOf<LinkTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        askForNotifications()
        // After a rotation or process restart the saved back stack already has the page
        if (savedInstanceState == null) open(intent)
        setContent { Root(pendingLink = pendingLink, onLinkShown = { pendingLink = null }) }
    }

    override fun onResume() {
        super.onResume()
        // AppHub is open: the notice that it was updated is no use any more
        AppUpdatedNotification.cancel(this)
    }

    /** Without this the notification that keeps the sessions alive in the background is never shown (Android 13 and later). */
    private fun askForNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        open(intent)
    }

    private fun open(intent: Intent) {
        if (intent.action != Intent.ACTION_VIEW) return
        val data = intent.dataString
        DeepLink.parse(data)?.let { link ->
            // The id is looked up in apps.json of the common repo; an id it does not know leaves the app on Home
            lifecycleScope.launch {
                val repo = try {
                    api.appRepos()[link.id]
                } catch (e: Exception) {
                    Logger.w("Could not read the AppHub ids from apps.json for ${link.id}#${link.number}", e)
                    null
                }
                if (repo != null) pendingLink = LinkTarget.PullRequest(PullRequestRef(repo, link.number))
            }
            return
        }
        val id = DeepLink.parseAppId(data) ?: return
        // The id is looked up in apps.json of the common repo; an id it does not know leaves the app on Home
        lifecycleScope.launch {
            val repo = try {
                api.appRepos()[id]
            } catch (_: Exception) {
                null
            }
            if (repo != null) pendingLink = LinkTarget.App(repo)
        }
    }
}
