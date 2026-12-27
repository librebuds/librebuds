// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.ui

import io.github.librebuds.companion.DetectedBuds
import io.github.librebuds.protocol.command.BatteryState
import io.github.librebuds.protocol.profile.Profile
import io.github.librebuds.state.BudsState
import io.github.librebuds.state.LinkState
import io.github.librebuds.state.DEMO_ADDRESS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PairsTest {
    private val address = "AA:BB:CC:DD:EE:FF"
    private val bud = DetectedBuds(name = "HUAWEI FreeBuds 6", address = address, profileId = "generic", model = "FreeBuds 6", bondedName = "HUAWEI FreeBuds 6")
    private val battery = BatteryState(80, 80, 70, 60, false, false, false)
    private val noProfiles: (String) -> Profile? = { null }

    private fun detection(connected: Boolean) = Detection(
        buds = listOf(bud),
        connected = if (connected) setOf(address.uppercase()) else emptySet(),
        permissionMissing = false,
    )

    @Test
    fun connectedRowShowsLiveBatteryInFullColour() {
        val state = BudsState(link = LinkState.CONNECTED, address = address, battery = battery, updatedAtMillis = 1_000L)

        val row = pairRows(detection(connected = false), state, showDemo = false, profileOf = noProfiles).single()

        assertTrue(row.connected)
        assertEquals("L 80% · R 70% · Case 60%", row.battery)
    }

    @Test
    fun aPairedButDisconnectedPairIsNotListed() {
        // The controller's last pair, with a stored battery, but no link and nothing connected to the phone.
        val state = BudsState(link = LinkState.DISCONNECTED, address = address, battery = battery, updatedAtMillis = 2_000L)
        assertTrue(pairRows(detection(connected = false), state, showDemo = false, profileOf = noProfiles).isEmpty())
    }

    @Test
    fun takenOverWithoutTheEarbudsOnThePhoneIsNotListed() {
        val state = BudsState(link = LinkState.TAKEN_OVER, address = address, battery = battery, updatedAtMillis = 3_000L)
        assertTrue(pairRows(detection(connected = false), state, showDemo = false, profileOf = noProfiles).isEmpty())
        // Still connected to the phone (another device holds the control channel): listed, without battery.
        val row = pairRows(detection(connected = true), state, showDemo = false, profileOf = noProfiles).single()
        assertTrue(row.connected)
        assertNull(row.battery)
    }

    @Test
    fun noPairedFreeBudsMeansAnEmptyList() {
        val none = Detection(buds = emptyList(), connected = emptySet(), permissionMissing = false)
        assertTrue(pairRows(none, BudsState(), showDemo = false, profileOf = noProfiles).isEmpty())
        assertTrue(pairRows(none, BudsState(link = LinkState.CONNECTED, address = address), showDemo = false, profileOf = noProfiles).isEmpty())
    }

    @Test
    fun audioConnectedButNotTheCurrentlyTrackedPairShowsConnectedWithoutStaleData() {
        // A2DP is up for this bud (detection says connected), but the controller link is held by a
        // different address, so there is no battery reading to show and no "last seen" time either.
        val state = BudsState(link = LinkState.CONNECTED, address = "11:22:33:44:55:66", battery = battery, updatedAtMillis = 5_000L)

        val row = pairRows(detection(connected = true), state, showDemo = false, profileOf = noProfiles).single()

        assertTrue(row.connected)
        assertNull(row.battery)
    }

    private fun row(address: String, connected: Boolean, name: String = address) =
        PairRow(address = address, name = name, model = null, connected = connected, battery = null)

    private val a = "AA:AA:AA:AA:AA:AA"
    private val b = "BB:BB:BB:BB:BB:BB"
    private val c = "CC:CC:CC:CC:CC:CC"

    @Test
    fun startPairIsNoneWithAnEmptyList() {
        assertNull(chooseStartPair(emptyList(), emptyMap(), BudsState()))
    }

    @Test
    fun startPairPrefersAConnectedRowOverTheDemoRow() {
        val pairs = listOf(row(DEMO_ADDRESS, connected = false), row(b, connected = true))
        assertEquals(b, chooseStartPair(pairs, emptyMap(), BudsState()))
    }

    @Test
    fun startPairAmongSeveralConnectedIsTheMostRecentlyConnected() {
        val pairs = listOf(row(a, true), row(b, true), row(c, true))
        assertEquals(c, chooseStartPair(pairs, mapOf(a to 1L, b to 2L, c to 3L), BudsState()))
        assertEquals(a, chooseStartPair(pairs, emptyMap(), BudsState()))
    }

    @Test
    fun startPairAmongSeveralConnectedIsTheOneTheControllerHolds() {
        // The controller already talks to a; showing b would show a pair it does not control.
        val pairs = listOf(row(a, true), row(b, true))
        for (link in listOf(LinkState.CONNECTED, LinkState.CONNECTING, LinkState.TAKEN_OVER)) {
            assertEquals(link.name, a, chooseStartPair(pairs, mapOf(a to 1L, b to 2L), BudsState(link = link, address = a)))
        }
        // A controller that lost its link does not count as holding the pair.
        assertEquals(b, chooseStartPair(pairs, mapOf(a to 1L, b to 2L), BudsState(link = LinkState.DISCONNECTED, address = a)))
    }

    @Test
    fun lastUsedPairedIsTheControllersPairThenTheMostRecentlyConnectedThenTheFirst() {
        val paired = buds(a to "Alpha", b to "beta", c to "Gamma")
        assertNull(lastUsedPaired(emptyList(), emptyMap(), BudsState()))
        assertEquals(a, lastUsedPaired(paired, mapOf(b to 5L, c to 9L), BudsState(address = a.lowercase()))?.address)
        assertEquals(c, lastUsedPaired(paired, mapOf(b to 5L, c to 9L), BudsState())?.address)
        assertEquals(a, lastUsedPaired(paired, emptyMap(), BudsState())?.address)
        // A last used pair that is no longer paired is skipped.
        assertEquals(b, lastUsedPaired(paired, mapOf(b to 2L), BudsState(address = "DD:DD:DD:DD:DD:DD"))?.address)
    }

    private fun buds(vararg names: Pair<String, String>) = names.map { (address, name) -> DetectedBuds(name, address, "generic", null, name) }

    @Test
    fun listShowsOnlyConnectedPairsMostRecentlyConnectedFirst() {
        val d = "DD:DD:DD:DD:DD:DD"
        val detection = Detection(
            buds = buds(a to "Alpha", b to "beta", c to "Gamma", d to "Delta"),
            connected = setOf(c, d),
            permissionMissing = false,
            lastConnectedAt = mapOf(a to 10L, b to 30L, c to 5L, d to 7L),
        )

        val rows = pairRows(detection, BudsState(), showDemo = false, profileOf = noProfiles)

        // a and b connected more recently but are not connected now: not listed.
        assertEquals(listOf(d, c), rows.map { it.address })
        assertTrue(rows.all { it.connected })
    }

    @Test
    fun listOrderFallsBackToNameThenAddressSoItIsStable() {
        val twin = "AB:AB:AB:AB:AB:AB"
        val detection = Detection(
            buds = buds(c to "Gamma", b to "beta", twin to "Alpha", a to "Alpha"),
            connected = setOf(a, b, c, twin),
            permissionMissing = false,
            lastConnectedAt = mapOf(c to 50L),
        )

        val rows = pairRows(detection, BudsState(), showDemo = false, profileOf = noProfiles)

        // Gamma connected most recently; the never connected follow by name, the same name by address.
        assertEquals(listOf(c, a, twin, b), rows.map { it.address })
        // Two pairs with the same name are told apart by the address.
        assertEquals("Alpha · AA:AA", rows[1].label)
        // Reading again in another order gives the same list.
        val shuffled = detection.copy(buds = detection.buds.reversed())
        assertEquals(rows.map { it.address }, pairRows(shuffled, BudsState(), showDemo = false, profileOf = noProfiles).map { it.address })
    }

    @Test
    fun thePairTheControllerHoldsCountsAsConnectedForTheList() {
        val detection = Detection(buds = buds(a to "Alpha", b to "beta"), connected = emptySet(), permissionMissing = false, lastConnectedAt = mapOf(a to 9L))
        val rows = pairRows(detection, BudsState(link = LinkState.CONNECTED, address = b.lowercase(), battery = battery), showDemo = false, profileOf = noProfiles)
        assertEquals(listOf(b), rows.map { it.address })
        assertEquals("L 80% · R 70% · Case 60%", rows.single().battery)
    }

    @Test
    fun theDemoPairStaysFirstInDemoMode() {
        val demoState = BudsState(link = LinkState.CONNECTED, address = DEMO_ADDRESS, battery = battery)
        val detection = Detection(buds = buds(a to "Alpha", b to "beta"), connected = setOf(b), permissionMissing = false)
        val rows = pairRows(detection, demoState, showDemo = true, profileOf = noProfiles)
        assertEquals(listOf(DEMO_ADDRESS, b), rows.map { it.address })
        assertEquals(DEMO_ADDRESS, chooseStartPair(rows, emptyMap(), demoState))
        // Demo mode with no real FreeBuds connected: only the demo row.
        val none = detection.copy(connected = emptySet())
        assertEquals(listOf(DEMO_ADDRESS), pairRows(none, demoState, showDemo = true, profileOf = noProfiles).map { it.address })
    }

    @Test
    fun startOpensTheLaunchPairWhenItIsKnown() {
        val pairs = listOf(row(a, connected = true), row(b, connected = true))
        assertEquals(b, startPair(pairs, launchAddress = b.lowercase())?.address)
        // An unknown launch pair is ignored and the list shows.
        assertNull(startPair(pairs, launchAddress = "DD:DD:DD:DD:DD:DD"))
    }

    @Test
    fun plainStartAlwaysShowsTheList() {
        // Connected, connecting or a single known pair: the app still starts on the list.
        assertNull(startPair(listOf(row(a, connected = true), row(b, connected = true))))
        assertNull(startPair(listOf(row(a, connected = true))))
        assertNull(startPair(emptyList()))
    }

    @Test
    fun descriptionShowsTheBatteryOnlyWhileConnected() {
        assertEquals("FreeBuds 6 · L 100%", pairDescriptionText("FreeBuds 6", "L 100%"))
        // Greyed rows say nothing about not being connected; the grey does.
        assertEquals("FreeBuds 6", pairDescriptionText("FreeBuds 6", null))
    }

    @Test
    fun rowsShowTheColourOfTheirOwnPair() {
        val live = BudsState(link = LinkState.CONNECTED, address = address.lowercase(), subModelId = 2)
        val remembered = detection(connected = true).copy(variants = mapOf(address to 7))
        fun variant(detection: Detection, state: BudsState) = pairRows(detection, state, showDemo = false, profileOf = noProfiles).single().variant

        assertEquals(2, variant(remembered, live))
        // Without a control link, or while the controller holds another pair, the last known colour stays.
        assertEquals(7, variant(remembered, BudsState()))
        assertEquals(7, variant(remembered, live.copy(address = "11:22:33:44:55:66")))
        assertEquals(7, variant(remembered, live.copy(subModelId = null)))
        assertNull(variant(detection(connected = true), live.copy(address = "11:22:33:44:55:66")))
    }
}
