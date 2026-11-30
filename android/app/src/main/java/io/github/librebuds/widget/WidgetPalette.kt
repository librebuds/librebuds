// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.widget

import android.content.Context
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import io.github.librebuds.R
import io.github.librebuds.state.AppPreferences

/**
 * Colours a widget draws with. Widgets cannot use the Compose theme, so the app's light/dark/system
 * choice is resolved here and applied to every colour the RemoteViews set. A forced theme therefore
 * applies to widgets even when the system is in the other mode.
 */
data class WidgetPalette(
    @param:DrawableRes val background: Int,
    @param:DrawableRes val accent: Int,
    @param:ColorInt val text: Int,
    @param:ColorInt val secondary: Int,
    @param:ColorInt val onAccent: Int,
)

fun widgetPalette(context: Context): WidgetPalette {
    val dark = AppPreferences(context).themeMode.isDark(context)
    return if (dark) {
        WidgetPalette(
            background = R.drawable.widget_background_dark,
            accent = R.drawable.widget_accent_dark,
            text = context.getColor(R.color.widget_dark_text),
            secondary = context.getColor(R.color.widget_dark_secondary),
            onAccent = context.getColor(R.color.widget_on_accent_fixed),
        )
    } else {
        WidgetPalette(
            background = R.drawable.widget_background_light,
            accent = R.drawable.widget_accent_light,
            text = context.getColor(R.color.widget_light_text),
            secondary = context.getColor(R.color.widget_light_secondary),
            onAccent = context.getColor(R.color.widget_on_accent_fixed),
        )
    }
}
