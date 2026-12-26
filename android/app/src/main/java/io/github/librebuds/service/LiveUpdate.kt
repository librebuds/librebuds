// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.service

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import io.github.librebuds.protocol.command.BatteryState
import io.github.librebuds.protocol.profile.Profile
import io.github.librebuds.state.BudsState
import io.github.librebuds.ui.model.NoiseControlMode
import io.github.librebuds.ui.model.offeredModes

/** What the notification adds as a Live Update: the status bar [chip] text (null: icon only) and a button per mode. */
data class LiveContent(val chip: String?, val modes: List<NoiseControlMode>, val current: NoiseControlMode?)

/** The Live Update for [state], or null while there is no live link: then it is the plain notification. */
fun liveContent(state: BudsState, profile: Profile, showOffMode: Boolean): LiveContent? {
    if (!state.isConnected) return null
    // Three modes exist, which is also the most buttons a notification shows.
    return LiveContent(chipText(state.battery), offeredModes(profile, showOffMode), NoiseControlMode.of(state.anc))
}

/** The lower earbud level, the one that runs out first; Android shows fewer than 7 characters in full. */
fun chipText(battery: BatteryState?): String? =
    (listOfNotNull(battery?.left, battery?.right).minOrNull() ?: battery?.overall)?.let { "$it%" }

/**
 * Whether this Android can promote our notification. The API level alone does not tell: the first
 * Android 16 has the API but promotes only colorized notifications, and its first quarterly release,
 * still level 36.0, brought today's rules together with this permission.
 */
fun liveUpdatesSupported(context: Context): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA && try {
    context.packageManager.getPermissionInfo("android.permission.POST_PROMOTED_NOTIFICATIONS", 0)
    true
} catch (e: PackageManager.NameNotFoundException) {
    false
}
