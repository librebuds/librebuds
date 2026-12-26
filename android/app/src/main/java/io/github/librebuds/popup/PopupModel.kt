// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.popup

import io.github.librebuds.beacon.BudBatteries
import io.github.librebuds.protocol.beacon.Beacon
import io.github.librebuds.protocol.beacon.BeaconBattery
import io.github.librebuds.protocol.profile.Profile
import io.github.librebuds.state.BudsState
import io.github.librebuds.ui.model.Battery
import io.github.librebuds.ui.model.BatteryComponent
import io.github.librebuds.ui.model.BatteryStatus
import io.github.librebuds.ui.model.toUiBatteries

/**
 * [profileId] ties the popup to one model, so live state from other connected earbuds is never mixed in;
 * [variant] is the colour the beacon named, if it did.
 */
data class PopupModel(val title: String, val art: String, val batteries: List<Battery>, val connected: Boolean, val profileId: String, val variant: Int? = null)

fun popupModel(beacon: Beacon, profile: Profile): PopupModel =
    popupModel(profile, BudBatteries(left = beacon.left, right = beacon.right, case = beacon.case), beacon.subModelId)

/** The popup for [profile] with the beacon [levels] that are known (left, right, case; any may be missing). */
fun popupModel(profile: Profile, levels: BudBatteries, variant: Int? = null): PopupModel {
    fun ui(component: Int, battery: BeaconBattery?) = battery?.let {
        Battery(component, it.percent, if (it.charging) BatteryStatus.CHARGING else BatteryStatus.NOT_CHARGING)
    }
    val batteries = listOfNotNull(
        ui(BatteryComponent.LEFT, levels.left),
        ui(BatteryComponent.RIGHT, levels.right),
        ui(BatteryComponent.CASE, levels.case),
    )
    return PopupModel(title = profile.name, art = profile.art, batteries = batteries, connected = false, profileId = profile.id, variant = variant)
}

/**
 * Once these earbuds connect, the exact battery from the control channel replaces the beacon values.
 * Any other state (connecting, disconnected again, or other earbuds) shows them as not connected and
 * keeps the last battery values; state of other earbuds never changes the battery.
 */
fun PopupModel.withState(state: BudsState): PopupModel {
    if (!state.isConnected || state.profileId != profileId) return copy(connected = false)
    val live = state.battery.toUiBatteries()
    return copy(batteries = live.ifEmpty { batteries }, connected = true)
}
