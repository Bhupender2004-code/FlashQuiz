package com.bhupendra.flashquiz.ui.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

object ExternalLinkLauncher {

    fun createBrowserViewIntent(url: String): Intent {
        return Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
    }

    fun openUrl(
        context: Context,
        url: String,
        onNoBrowserAvailable: () -> Unit
    ): Boolean {
        val intent = createBrowserViewIntent(url)
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            onNoBrowserAvailable()
            false
        } catch (_: SecurityException) {
            onNoBrowserAvailable()
            false
        }
    }
}
