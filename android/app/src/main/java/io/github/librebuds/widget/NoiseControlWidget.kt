// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import io.github.librebuds.LibreBudsApp
import io.github.librebuds.R
import io.github.librebuds.protocol.command.AncMode
import io.github.librebuds.state.AppPreferences
import io.github.librebuds.state.BudsState
import io.github.librebuds.ui.model.NoiseControlMode
import io.github.librebuds.ui.model.listedMode
import io.github.librebuds.ui.model.offeredModes
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Home-screen widget with one button per noise-control mode the model's profile lists; the active
 * mode is highlighted.
 */
class NoiseControlWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val showOff = AppPreferences(context).showOffMode
        appWidgetManager.updateAppWidget(appWidgetIds, render(context, LibreBudsApp.from(context).repository.state.value, showOff))
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SET_NOISE_MODE) {
            super.onReceive(context, intent)
            return
        }
        val app = LibreBudsApp.from(context)
        val repository = app.repository
        // A button rendered for an earlier model can still fire; never send a mode this one does not list.
        val mode = listedMode(intent.getIntExtra(EXTRA_MODE, -1), app.profile(repository.state.value.profileId)) ?: return
        val pending = goAsync()
        // The controller is confined to the main thread, like the app scope it runs on.
        app.appScope.launch {
            try {
                // Covers a full setAnc: 1.5 s settle plus a read with 3 attempts of 3 s each. The
                // widget itself follows the state flow, so a late result still reaches it.
                val result = withTimeoutOrNull(SET_TIMEOUT_MILLIS) { repository.setAnc(mode) }
                result?.onFailure { Log.w(TAG, "Setting noise mode $mode failed", it) }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_SET_NOISE_MODE = "io.github.librebuds.action.SET_NOISE_MODE"
        const val EXTRA_MODE = "mode"
        private const val TAG = "NoiseControlWidget"
        private const val SET_TIMEOUT_MILLIS = 11_000L

        private class Button(val mode: NoiseControlMode, val container: Int, val icon: Int, val label: Int)

        private val buttons = listOf(
            Button(NoiseControlMode.OFF, R.id.widget_mode_off, R.id.widget_mode_off_icon, R.id.widget_mode_off_label),
            Button(NoiseControlMode.NOISE_CANCELLATION, R.id.widget_mode_cancellation, R.id.widget_mode_cancellation_icon, R.id.widget_mode_cancellation_label),
            Button(NoiseControlMode.AWARENESS, R.id.widget_mode_awareness, R.id.widget_mode_awareness_icon, R.id.widget_mode_awareness_label),
        )

        fun render(context: Context, state: BudsState, showOffMode: Boolean): RemoteViews {
            val offered = offeredModes(LibreBudsApp.from(context).profile(state.profileId), showOffMode)
            val selected = NoiseControlMode.of(state.anc).takeIf { state.isConnected }
            val selectedColor = context.getColor(R.color.widget_on_accent)
            val normalColor = context.getColor(R.color.widget_text)
            return RemoteViews(context.packageName, R.layout.widget_noise_control).apply {
                buttons.forEach { button ->
                    if (button.mode !in offered) {
                        setViewVisibility(button.container, View.GONE)
                        return@forEach
                    }
                    setViewVisibility(button.container, View.VISIBLE)
                    val active = button.mode == selected
                    val color = if (active) selectedColor else normalColor
                    setInt(button.container, "setBackgroundResource", if (active) R.drawable.widget_mode_selected else 0)
                    setInt(button.icon, "setColorFilter", color)
                    setTextColor(button.label, color)
                    setOnClickPendingIntent(button.container, modeIntent(context, button.mode.anc))
                }
            }
        }

        /** Sets [mode] through this receiver, which is not exported; the notification buttons use it too. */
        fun modeIntent(context: Context, mode: AncMode): PendingIntent {
            val intent = Intent(context, NoiseControlWidget::class.java)
                .setAction(ACTION_SET_NOISE_MODE)
                .putExtra(EXTRA_MODE, mode.code)
            // Extras do not make PendingIntents distinct, so each mode needs its own request code.
            return PendingIntent.getBroadcast(context, mode.code, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
    }
}
