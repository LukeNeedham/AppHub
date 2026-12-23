package com.lukeneedham.apphub.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.lukeneedham.apphub.domain.OverlayPermission

class AndroidOverlayPermission(private val context: Context) : OverlayPermission {

    override val isGranted: Boolean get() = Settings.canDrawOverlays(context)

    override fun request() {
        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
