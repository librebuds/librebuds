// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.ui.theme

import android.content.Context
import android.content.res.Configuration

/** Whether the app and its widgets follow the system dark mode, or stay light/dark regardless. */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }

    fun isDark(context: Context): Boolean = isDark(
        context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES,
    )

    /** The next choice for the settings row: system -> light -> dark -> system. */
    fun next(): ThemeMode = entries[(ordinal + 1) % entries.size]
}
