// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.widget

import io.github.librebuds.ui.model.NoiseControlMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BatteryWidgetSizingTest {
    @Test
    fun cyclesThroughTheOfferedModesAndWraps() {
        val offered = listOf(NoiseControlMode.OFF, NoiseControlMode.NOISE_CANCELLATION, NoiseControlMode.AWARENESS)
        assertEquals(NoiseControlMode.OFF, nextNoiseMode(offered, null))
        assertEquals(NoiseControlMode.NOISE_CANCELLATION, nextNoiseMode(offered, NoiseControlMode.OFF))
        assertEquals(NoiseControlMode.AWARENESS, nextNoiseMode(offered, NoiseControlMode.NOISE_CANCELLATION))
        assertEquals(NoiseControlMode.OFF, nextNoiseMode(offered, NoiseControlMode.AWARENESS))
    }

    @Test
    fun unknownModeStartsAtTheFirstOfferedOne() {
        val offered = listOf(NoiseControlMode.OFF, NoiseControlMode.AWARENESS)
        assertEquals(NoiseControlMode.OFF, nextNoiseMode(offered, NoiseControlMode.NOISE_CANCELLATION))
        assertNull(nextNoiseMode(emptyList(), NoiseControlMode.OFF))
    }
}
