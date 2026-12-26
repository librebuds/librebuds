// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.ui.screens

import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.librebuds.service.BudsService
import io.github.librebuds.service.liveUpdatesSupported
import io.github.librebuds.state.AppPreferences

/** The Live Update choice as Settings shows it. [allowed] is Android's own per-app switch, changed only on the page [openSettings] opens. */
class LiveUpdateAccess(
    val enabled: Boolean,
    val allowed: Boolean,
    val onEnabledChange: (Boolean) -> Unit,
    val openSettings: () -> Unit,
)

/** Null where Android cannot show Live Updates. The system switch is read again whenever the app resumes. */
@Composable
fun rememberLiveUpdateAccess(preferences: AppPreferences): LiveUpdateAccess? {
    val context = LocalContext.current
    // The level check repeats part of liveUpdatesSupported, for lint.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA || !remember { liveUpdatesSupported(context) }) return null
    val manager = remember { context.getSystemService(NotificationManager::class.java) }
    var enabled by remember { mutableStateOf(preferences.liveUpdates) }
    var allowed by remember { mutableStateOf(manager.canPostPromotedNotifications()) }
    LifecycleResumeEffect(Unit) {
        allowed = manager.canPostPromotedNotifications()
        onPauseOrDispose { }
    }
    return LiveUpdateAccess(
        enabled = enabled,
        allowed = allowed,
        onEnabledChange = {
            enabled = it
            preferences.liveUpdates = it
            // A running service posts its notification again on every start.
            BudsService.start(context)
        },
        openSettings = { openPromotionSettings(context) },
    )
}

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
private fun openPromotionSettings(context: Context) {
    fun open(action: String) = context.startActivity(Intent(action).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
    try {
        open(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS)
    } catch (e: ActivityNotFoundException) {
        // Not every device has that page; the app's notification settings always exist.
        open(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
    }
}
