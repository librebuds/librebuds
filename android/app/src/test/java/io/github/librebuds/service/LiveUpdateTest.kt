// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.service

import io.github.librebuds.protocol.command.AncState
import io.github.librebuds.protocol.command.BatteryState
import io.github.librebuds.protocol.profile.Profile
import io.github.librebuds.protocol.profile.ProfileRegistry
import io.github.librebuds.state.BudsState
import io.github.librebuds.state.LinkState
import io.github.librebuds.ui.model.NoiseControlMode
import io.github.librebuds.ui.model.NoiseControlMode.AWARENESS
import io.github.librebuds.ui.model.NoiseControlMode.NOISE_CANCELLATION
import io.github.librebuds.ui.model.NoiseControlMode.OFF
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveUpdateTest {
    private fun profile(capabilities: String): Profile =
        ProfileRegistry.fromJson(listOf("""{"id":"p","name":"P","capabilities":{$capabilities}}""")).profiles.single()

    private val allModes = profile(""""anc":{}""")
    private fun battery(left: Int?, right: Int?, overall: Int? = null) = BatteryState(overall, left, right, 60, false, false, false)
    private val connected = BudsState(link = LinkState.CONNECTED, battery = battery(85, 80), anc = AncState(modeCode = 2, level = 1))

    @Test
    fun theChipShowsTheLowerEarbud() {
        assertEquals("80%", chipText(battery(85, 80)))
        assertEquals("40%", chipText(battery(40, null)))
        // Models with one battery report only the overall level.
        assertEquals("70%", chipText(battery(null, null, overall = 70)))
        assertNull(chipText(battery(null, null)))
        assertNull(chipText(null))
        // Android always shows a chip text of fewer than 7 characters in full.
        assertTrue(chipText(battery(100, 100))!!.length < 7)
    }

    @Test
    fun offersTheProfilesModesAndMarksTheCurrentOne() {
        assertEquals(LiveContent("80%", listOf(OFF, NOISE_CANCELLATION, AWARENESS), AWARENESS), liveContent(connected, allModes, showOffMode = true))
        assertEquals(listOf(NOISE_CANCELLATION, AWARENESS), liveContent(connected, allModes, showOffMode = false)?.modes)
        val twoModes = profile(""""anc":{"modes":["off","cancellation"]}""")
        assertEquals(listOf(OFF, NOISE_CANCELLATION), liveContent(connected, twoModes, showOffMode = false)?.modes)
        assertEquals(emptyList<NoiseControlMode>(), liveContent(connected, profile(""""battery":{}"""), showOffMode = true)?.modes)
        assertNull(liveContent(connected.copy(anc = null), allModes, showOffMode = true)?.current)
    }

    @Test
    fun neverMoreActionsThanANotificationShows() {
        assertTrue(liveContent(connected, allModes, showOffMode = true)!!.modes.size <= 3)
    }

    @Test
    fun onlyALiveLinkIsALiveUpdate() {
        for (link in LinkState.entries - LinkState.CONNECTED) assertNull(liveContent(connected.copy(link = link), allModes, showOffMode = true))
    }
}
