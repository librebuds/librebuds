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
import io.github.librebuds.state.BudsState
import io.github.librebuds.ui.model.NoiseControlMode
import io.github.librebuds.ui.model.offeredModes
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Shared behaviour for the three battery widget sizes. Each concrete provider has one fixed cell
 * size so the launcher offers all three in the widget picker:
 * [BatteryWidget] 2x1, [BatteryWidgetWide] 4x1 and [BatteryWidgetSquare] 2x2. The 4x1 and 2x2
 * layouts also carry one button that cycles noise control off -> cancellation -> awareness.
 */
abstract class BatteryWidgetBase : AppWidgetProvider() {
    protected abstract val size: BatteryWidgetSize

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateBatteryWidgets(context, appWidgetManager, appWidgetIds, LibreBudsApp.from(context).repository.state.value, size, javaClass)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_CYCLE_NOISE) {
            super.onReceive(context, intent)
            return
        }
        val app = LibreBudsApp.from(context)
        val state = app.repository.state.value
        if (!state.isConnected) return
        val offered = offeredModes(app.profile(state.profileId), showOff = true)
        val next = nextNoiseMode(offered, NoiseControlMode.of(state.anc)) ?: return
        val pending = goAsync()
        // The controller is confined to the main thread, like the app scope it runs on.
        app.appScope.launch {
            try {
                val result = withTimeoutOrNull(SET_TIMEOUT_MILLIS) { app.repository.setAnc(next.anc) }
                result?.onFailure { Log.w(TAG, "Cycling noise mode to $next failed", it) }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_CYCLE_NOISE = "io.github.librebuds.action.CYCLE_NOISE"
        internal const val TAG = "BatteryWidget"
        private const val SET_TIMEOUT_MILLIS = 11_000L
    }
}

/** 2x1: left, right and case battery levels. */
class BatteryWidget : BatteryWidgetBase() {
    override val size = BatteryWidgetSize.COMPACT
}

/** 4x1: battery levels and one noise-control cycle button. */
class BatteryWidgetWide : BatteryWidgetBase() {
    override val size = BatteryWidgetSize.WIDE
}

/** 2x2: battery levels and one noise-control cycle button. */
class BatteryWidgetSquare : BatteryWidgetBase() {
    override val size = BatteryWidgetSize.SQUARE
}

/** Pushes [state] to the placed widgets of one size. */
fun updateBatteryWidgets(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
    state: BudsState,
    size: BatteryWidgetSize,
    receiver: Class<out AppWidgetProvider>,
) {
    if (appWidgetIds.isEmpty()) return
    val views = renderBatteryWidget(context, state, size, receiver)
    appWidgetManager.updateAppWidget(appWidgetIds, views)
}

fun renderBatteryWidget(
    context: Context,
    state: BudsState,
    size: BatteryWidgetSize,
    receiver: Class<out AppWidgetProvider>,
): RemoteViews {
    val battery = state.battery.takeIf { state.isConnected }
    val layout = when (size) {
        BatteryWidgetSize.COMPACT -> R.layout.widget_battery_compact
        BatteryWidgetSize.WIDE -> R.layout.widget_battery_wide
        BatteryWidgetSize.SQUARE -> R.layout.widget_battery_square
    }
    val palette = widgetPalette(context)
    return RemoteViews(context.packageName, layout).apply {
        setInt(android.R.id.background, "setBackgroundResource", palette.background)
        setTextViewText(R.id.widget_battery_left, level(battery?.left, battery?.leftCharging))
        setTextViewText(R.id.widget_battery_right, level(battery?.right, battery?.rightCharging))
        setTextViewText(R.id.widget_battery_case, level(battery?.case, battery?.caseCharging))
        for (id in listOf(R.id.widget_battery_left, R.id.widget_battery_right, R.id.widget_battery_case)) {
            setTextColor(id, palette.text)
        }
        for (id in listOf(R.id.widget_battery_left_label, R.id.widget_battery_right_label, R.id.widget_battery_case_label)) {
            setTextColor(id, palette.secondary)
        }
        if (size != BatteryWidgetSize.COMPACT) renderNoiseButton(context, state, receiver, palette)
    }
}

private fun RemoteViews.renderNoiseButton(
    context: Context,
    state: BudsState,
    receiver: Class<out AppWidgetProvider>,
    palette: WidgetPalette,
) {
    val offered = offeredModes(LibreBudsApp.from(context).profile(state.profileId), showOff = true)
    if (offered.size < 2) {
        setViewVisibility(R.id.widget_anc_button, View.GONE)
        return
    }
    setViewVisibility(R.id.widget_anc_button, View.VISIBLE)
    val mode = NoiseControlMode.of(state.anc)?.takeIf { it in offered } ?: offered.first()
    setImageViewResource(R.id.widget_anc_icon, icon(mode))
    setTextViewText(R.id.widget_anc_label, context.getString(label(mode)))
    setInt(R.id.widget_anc_button, "setBackgroundResource", palette.accent)
    setInt(R.id.widget_anc_icon, "setColorFilter", palette.onAccent)
    setTextColor(R.id.widget_anc_label, palette.onAccent)
    setOnClickPendingIntent(R.id.widget_anc_button, cycleIntent(context, receiver))
}

private fun icon(mode: NoiseControlMode): Int = when (mode) {
    NoiseControlMode.OFF -> R.drawable.ic_mode_off
    NoiseControlMode.NOISE_CANCELLATION -> R.drawable.ic_mode_cancellation
    NoiseControlMode.AWARENESS -> R.drawable.ic_mode_awareness
}

private fun label(mode: NoiseControlMode): Int = when (mode) {
    NoiseControlMode.OFF -> R.string.off
    NoiseControlMode.NOISE_CANCELLATION -> R.string.widget_anc
    NoiseControlMode.AWARENESS -> R.string.awareness
}

private fun cycleIntent(context: Context, receiver: Class<out AppWidgetProvider>): PendingIntent {
    val intent = Intent(context, receiver).setAction(BatteryWidgetBase.ACTION_CYCLE_NOISE)
    return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}

private fun level(value: Int?, charging: Boolean?): String {
    if (value == null) return "--"
    return if (charging == true) "⚡$value%" else "$value%"
}
