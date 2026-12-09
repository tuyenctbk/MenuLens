package com.example.donation

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri

sealed interface ExternalLaunchOutcome {
    data object OpenedBrowserOrApp : ExternalLaunchOutcome
    data class CopiedFallback(val message: String) : ExternalLaunchOutcome
}

/**
 * Unwraps ContextThemeWrapper / Compose Dialog / ModalBottomSheet contexts cleanly
 * so BillingClient and Intent launchers always receive the underlying Activity session.
 */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object DonationLauncher {

    fun openUrlWithClipboardFallback(
        context: Context,
        url: String,
        channelLabel: String,
        hostActivity: Activity? = null
    ): ExternalLaunchOutcome {
        val resolvedActivity = hostActivity?.takeIf { !it.isFinishing && !it.isDestroyed }
            ?: context.findActivity()?.takeIf { !it.isFinishing && !it.isDestroyed }

        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            if (resolvedActivity == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return try {
            val launcherContext = resolvedActivity ?: context
            launcherContext.startActivity(intent)
            ExternalLaunchOutcome.OpenedBrowserOrApp
        } catch (_: ActivityNotFoundException) {
            copyToClipboard(context, channelLabel, url)
            ExternalLaunchOutcome.CopiedFallback(
                "No browser app found — $channelLabel link copied to your clipboard."
            )
        } catch (_: SecurityException) {
            copyToClipboard(context, channelLabel, url)
            ExternalLaunchOutcome.CopiedFallback(
                "$channelLabel link copied to your clipboard."
            )
        }
    }

    fun shareLink(
        context: Context,
        url: String,
        chooserTitle: String,
        hostActivity: Activity? = null
    ): ExternalLaunchOutcome {
        val resolvedActivity = hostActivity?.takeIf { !it.isFinishing && !it.isDestroyed }
            ?: context.findActivity()?.takeIf { !it.isFinishing && !it.isDestroyed }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, url)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            if (resolvedActivity == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return try {
            val launcherContext = resolvedActivity ?: context
            launcherContext.startActivity(chooser)
            ExternalLaunchOutcome.OpenedBrowserOrApp
        } catch (_: Exception) {
            copyToClipboard(context, chooserTitle, url)
            ExternalLaunchOutcome.CopiedFallback("Link copied to your clipboard.")
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}
