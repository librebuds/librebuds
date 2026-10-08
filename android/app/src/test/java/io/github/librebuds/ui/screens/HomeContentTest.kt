// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.ui.screens

import io.github.librebuds.ui.PairRow
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeContentTest {
    private val row = PairRow("AA:AA:AA:AA:AA:AA", "FreeBuds Pro 5", model = null, connected = true, battery = null)

    @Test
    fun connectedPairsShowTheList() {
        assertEquals(HomeContent.LIST, homeContent(listOf(row), permissionMissing = false, settled = true, anyPaired = true))
        // Shown at once, even before the first settled read.
        assertEquals(HomeContent.LIST, homeContent(listOf(row), permissionMissing = false, settled = false, anyPaired = true))
    }

    @Test
    fun pairedButNoneConnectedIsTheNotConnectedEmptyState() {
        assertEquals(HomeContent.NOT_CONNECTED, homeContent(emptyList(), permissionMissing = false, settled = true, anyPaired = true))
    }

    @Test
    fun nothingPairedIsTheNonePairedEmptyState() {
        assertEquals(HomeContent.NONE_PAIRED, homeContent(emptyList(), permissionMissing = false, settled = true, anyPaired = false))
    }

    @Test
    fun theEmptyStateWaitsForASettledReadSoItNeverFlashes() {
        assertEquals(HomeContent.LOADING, homeContent(emptyList(), permissionMissing = false, settled = false, anyPaired = true))
    }

    @Test
    fun aMissingPermissionWinsOverEverything() {
        assertEquals(HomeContent.PERMISSION_MISSING, homeContent(emptyList(), permissionMissing = true, settled = true, anyPaired = false))
        assertEquals(HomeContent.PERMISSION_MISSING, homeContent(listOf(row), permissionMissing = true, settled = true, anyPaired = true))
    }
}
