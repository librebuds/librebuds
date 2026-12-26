// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.automation

import io.github.librebuds.protocol.command.AncState
import io.github.librebuds.protocol.command.BatteryState
import io.github.librebuds.protocol.profile.Profile
import io.github.librebuds.protocol.profile.ProfileRegistry
import io.github.librebuds.session.AncRejectedException
import io.github.librebuds.session.NotConnectedException
import io.github.librebuds.session.SessionClosedException
import io.github.librebuds.session.SettingUnavailableException
import io.github.librebuds.state.BudsState
import io.github.librebuds.state.DeviceSettings
import io.github.librebuds.state.DeviceSummary
import io.github.librebuds.state.LinkState
import io.github.librebuds.ui.model.NoiseControlMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AutomationTest {
    private fun parse(action: String?, vararg extras: Pair<String, Any?>) = parseRequest(action, mapOf(*extras)::get)

    private fun profile(capabilities: String): Profile =
        ProfileRegistry.fromJson(listOf("""{"id":"p","name":"P","capabilities":{$capabilities}}""")).profiles.single()

    private val connected = BudsState(
        link = LinkState.CONNECTED,
        address = "AA:BB:CC:DD:EE:FF",
        name = "Anna's buds",
        profileId = "freebuds-5",
        battery = BatteryState(80, 85, 80, 60, false, false, true),
        anc = AncState(modeCode = 1, level = 3),
        device = DeviceSummary(model = "FreeBuds 5", firmware = "1.2.3", serial = "SERIAL01"),
        settings = DeviceSettings(lowLatency = false),
        inEar = true,
    )

    @Test
    fun parsesEveryNoiseControlMode() {
        assertEquals(AutomationRequest.SetNoiseControl(NoiseControlMode.OFF), parse(ACTION_SET_NOISE_CONTROL, "noise_control" to "off"))
        assertEquals(AutomationRequest.SetNoiseControl(NoiseControlMode.NOISE_CANCELLATION), parse(ACTION_SET_NOISE_CONTROL, "noise_control" to "noise_cancellation"))
        // What people type by hand in Tasker: a capital first letter, a trailing space.
        assertEquals(AutomationRequest.SetNoiseControl(NoiseControlMode.AWARENESS), parse(ACTION_SET_NOISE_CONTROL, "noise_control" to "Awareness "))
    }

    @Test
    fun parsesLowLatencyAsBooleanOrText() {
        // Tasker turns true and false into a boolean extra, and leaves on and off as text.
        for (on in listOf(true, "true", "on", "On")) assertEquals(AutomationRequest.SetLowLatency(true), parse(ACTION_SET_LOW_LATENCY, "low_latency" to on))
        for (off in listOf(false, "false", "off")) assertEquals(AutomationRequest.SetLowLatency(false), parse(ACTION_SET_LOW_LATENCY, "low_latency" to off))
    }

    @Test
    fun malformedExtrasAreInvalidNotACrash() {
        for (bad in listOf(null, "", "loud", 1, true, listOf("off"), Any())) {
            assertEquals(AutomationRequest.Invalid(COMMAND_SET_NOISE_CONTROL), parse(ACTION_SET_NOISE_CONTROL, "noise_control" to bad))
        }
        for (bad in listOf(null, "", "maybe", 1, 0L, listOf(true))) {
            assertEquals(AutomationRequest.Invalid(COMMAND_SET_LOW_LATENCY), parse(ACTION_SET_LOW_LATENCY, "low_latency" to bad))
        }
        assertEquals(AutomationRequest.Invalid(COMMAND_SET_NOISE_CONTROL), parse(ACTION_SET_NOISE_CONTROL))
    }

    @Test
    fun otherActionsAreNotOurs() {
        assertEquals(AutomationRequest.GetState, parse(ACTION_GET_STATE))
        assertNull(parse(null))
        assertNull(parse("io.github.librebuds.action.SET_NOISE_MODE", "mode" to 1))
        // Our own outgoing broadcasts are not commands.
        assertNull(parse(ACTION_STATE))
    }

    @Test
    fun onlyWhatTheProfileListsIsSent() {
        val twoModes = profile(""""anc":{"modes":["off","cancellation"]}""")
        assertNull(refusal(AutomationRequest.SetNoiseControl(NoiseControlMode.NOISE_CANCELLATION), connected, twoModes))
        assertEquals("not_supported", refusal(AutomationRequest.SetNoiseControl(NoiseControlMode.AWARENESS), connected, twoModes))
        assertEquals("not_supported", refusal(AutomationRequest.SetNoiseControl(NoiseControlMode.OFF), connected, profile(""""battery":{}""")))

        val lowLatency = profile(""""lowLatency":{}""")
        assertNull(refusal(AutomationRequest.SetLowLatency(true), connected, lowLatency))
        assertEquals("not_supported", refusal(AutomationRequest.SetLowLatency(true), connected, twoModes))
        // The profile lists it, but these earbuds said they do not have it.
        val without = connected.copy(settings = DeviceSettings(unsupported = setOf("lowLatency")))
        assertEquals("not_supported", refusal(AutomationRequest.SetLowLatency(true), without, lowLatency))
    }

    @Test
    fun nothingIsSentWithoutALink() {
        val all = profile(""""anc":{},"lowLatency":{}""")
        for (link in LinkState.entries - LinkState.CONNECTED) {
            assertEquals("not_connected", refusal(AutomationRequest.SetNoiseControl(NoiseControlMode.OFF), connected.copy(link = link), all))
            assertEquals("not_connected", refusal(AutomationRequest.SetLowLatency(true), connected.copy(link = link), all))
        }
        // An invalid request is reported as such, connected or not.
        assertEquals("invalid_value", refusal(AutomationRequest.Invalid(COMMAND_SET_LOW_LATENCY), BudsState(), all))
    }

    @Test
    fun failuresHaveAReason() {
        assertEquals("rejected", failureReason(AncRejectedException()))
        assertEquals("not_connected", failureReason(NotConnectedException()))
        assertEquals("no_reply", failureReason(SessionClosedException()))
        assertEquals("no_reply", failureReason(SettingUnavailableException()))
        assertEquals("not_supported", failureReason(UnsupportedOperationException()))
        assertEquals("unknown", failureReason(IllegalStateException()))
        assertEquals(mapOf("command" to "set_low_latency", "result" to "ok"), resultExtras(COMMAND_SET_LOW_LATENCY, null))
        assertEquals(mapOf("command" to "set_low_latency", "result" to "error", "reason" to "rejected"), resultExtras(COMMAND_SET_LOW_LATENCY, "rejected"))
    }

    @Test
    fun aConnectedStateHasEveryKnownValue() {
        assertEquals(
            mapOf(
                "connected" to true, "model" to "FreeBuds 5",
                "battery_left" to 85, "battery_right" to 80, "battery_case" to 60,
                "charging_left" to false, "charging_right" to false, "charging_case" to true,
                "noise_control" to "noise_cancellation", "low_latency" to false, "in_ear" to true,
            ),
            stateExtras(connected),
        )
    }

    @Test
    fun theColourIsNotBroadcast() {
        assertEquals(stateExtras(connected), stateExtras(connected.copy(subModelId = 2)))
    }

    @Test
    fun unknownValuesAreLeftOut() {
        assertEquals(mapOf("connected" to true), stateExtras(BudsState(link = LinkState.CONNECTED)))
        // The last known values of earbuds that are gone must not pass for current ones.
        for (link in LinkState.entries - LinkState.CONNECTED) assertEquals(mapOf("connected" to false), stateExtras(connected.copy(link = link)))
    }

    @Test
    fun nothingPersonalLeavesTheApp() {
        val sent = stateExtras(connected).values.map { it.toString() }
        for (secret in listOf("AA:BB:CC:DD:EE:FF", "Anna's buds", "SERIAL01", "1.2.3")) assertFalse(sent.any { secret in it })
    }

    @Test
    fun onlyARelevantChangeCountsAsOne() {
        val before = stateExtras(connected)
        assertEquals(before, stateExtras(connected.copy(updatedAtMillis = 5, name = "Other", multipointEnabled = true, settings = connected.settings.copy(soundQuality = 1))))
        assertNotEquals(before, stateExtras(connected.copy(battery = connected.battery?.copy(left = 84))))
        assertNotEquals(before, stateExtras(connected.copy(anc = AncState(modeCode = 2, level = 1))))
        assertNotEquals(before, stateExtras(connected.copy(link = LinkState.DISCONNECTED)))
        // Another cancellation level is the same mode.
        assertEquals(before, stateExtras(connected.copy(anc = AncState(modeCode = 1, level = 0))))
    }

    @Test
    fun aConnectIsOneChangeWithFreshValues() = runTest {
        val old = connected.copy(battery = connected.battery?.copy(left = 10, right = 10))
        val states = MutableStateFlow(old.copy(link = LinkState.DISCONNECTED))
        val sent = mutableListOf<Map<String, Any>>()
        backgroundScope.launch { stateChanges(states).collect(sent::add) }
        runCurrent()
        // The link comes up with the last known battery, then the reads replace it one by one.
        states.value = old
        delay(200)
        states.value = connected
        advanceTimeBy(SETTLE_MILLIS + 1)
        assertEquals(listOf(stateExtras(connected)), sent)
        // Nothing relevant changed, then something did.
        states.value = connected.copy(updatedAtMillis = 5)
        advanceTimeBy(SETTLE_MILLIS + 1)
        assertEquals(1, sent.size)
        states.value = connected.copy(link = LinkState.DISCONNECTED)
        advanceTimeBy(SETTLE_MILLIS + 1)
        assertEquals(mapOf("connected" to false), sent.last())
        assertEquals(2, sent.size)
    }

    @Test
    fun extraNamesAreTaskerVariableNamesAsTheyAre() {
        val names = stateExtras(connected).keys + resultExtras("c", "r").keys + EXTRA_TRIGGER
        // Tasker rewrites names that are not lower case, shorter than three characters, or with other symbols.
        assertTrue(names.all { it.matches(Regex("[a-z][a-z0-9_]+[a-z0-9]")) })
    }

    @Test
    fun aCommandWaitsForALinkOnlyWhileOneMayStillComeUp() {
        assertEquals(LINK_WAIT_MILLIS, linkWaitMillis(LinkState.CONNECTING, processAgeMillis = 1_000_000))
        // A process started by this broadcast has not looked for the earbuds yet.
        assertEquals(LINK_WAIT_MILLIS - 300, linkWaitMillis(LinkState.DISCONNECTED, processAgeMillis = 300))
        assertEquals(0, linkWaitMillis(LinkState.DISCONNECTED, processAgeMillis = 1_000_000))
        assertEquals(0, linkWaitMillis(LinkState.CONNECTED, processAgeMillis = 300))
        assertEquals(0, linkWaitMillis(LinkState.TAKEN_OVER, processAgeMillis = 300))
    }
}
