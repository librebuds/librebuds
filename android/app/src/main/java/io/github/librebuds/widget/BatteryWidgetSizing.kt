// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.widget

import io.github.librebuds.ui.model.NoiseControlMode

/** The three widget sizes offered in the launcher's widget picker: 2x1, 4x1 and 2x2. */
enum class BatteryWidgetSize { COMPACT, WIDE, SQUARE }

/** The next mode after [current] in [offered], wrapping around; the first mode when none is current. */
fun nextNoiseMode(offered: List<NoiseControlMode>, current: NoiseControlMode?): NoiseControlMode? {
    if (offered.isEmpty()) return null
    val index = offered.indexOf(current)
    return offered[(index + 1) % offered.size]
}
