package com.wordforge.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri

object StoreReviewLauncher {
    const val PLAY_STORE_PACKAGE = "com.android.vending"

    fun playStoreMarketUrl(packageName: String): String =
        "market://details?id=$packageName"

    fun playStoreWebUrl(packageName: String): String =
        "https://play.google.com/store/apps/details?id=$packageName"

    /**
     * Opens this app's Google Play Store listing so the user can leave a rating or review.
     * Prefers the Google Play app, falls back to the Play Store web page, and returns true
     * when a destination activity was launched.
     */
    fun openStoreReview(context: Context): Boolean {
        val packageName = context.packageName
        val needsNewTask = context !is Activity
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            playStoreMarketUrl(packageName).toUri(),
        ).apply {
            setPackage(PLAY_STORE_PACKAGE)
            if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            playStoreWebUrl(packageName).toUri(),
        ).apply {
            if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return launchWithFallback(
            launchPrimary = { context.startActivity(marketIntent) },
            launchFallback = { context.startActivity(webIntent) },
            onUnavailable = {
                Toast.makeText(
                    context,
                    "Install Google Play or a browser to rate WordForge.",
                    Toast.LENGTH_LONG,
                ).show()
            },
        )
    }

    internal fun launchWithFallback(
        launchPrimary: () -> Unit,
        launchFallback: () -> Unit,
        onUnavailable: () -> Unit,
    ): Boolean {
        return try {
            launchPrimary()
            true
        } catch (_: ActivityNotFoundException) {
            try {
                launchFallback()
                true
            } catch (_: ActivityNotFoundException) {
                onUnavailable()
                false
            }
        }
    }
}
