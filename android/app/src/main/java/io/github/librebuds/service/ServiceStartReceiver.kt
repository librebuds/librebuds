// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import io.github.librebuds.bt.AudioProfiles

/**
 * After a reboot and after an app update, starts the connection service when FreeBuds are already
 * connected, so they connect without opening the app first. Both broadcasts allow a foreground service
 * start from the background. A fresh process does not know the connections yet, so the start waits
 * (with the broadcast kept pending) until the audio profiles answered, at most [WAIT_MILLIS].
 */
class ServiceStartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val app = context.applicationContext
        val pending = goAsync()
        var done = false
        val finish = {
            if (!done) {
                done = true
                BudsService.start(app)
                pending.finish()
            }
        }
        AudioProfiles.acquire(app)
        AudioProfiles.whenComplete(finish)
        Handler(Looper.getMainLooper()).postDelayed(finish, WAIT_MILLIS)
    }

    private companion object {
        const val WAIT_MILLIS = 5_000L
    }
}
