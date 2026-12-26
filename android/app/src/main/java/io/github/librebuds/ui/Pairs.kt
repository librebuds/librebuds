// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.ui

import io.github.librebuds.companion.DetectedBuds
import io.github.librebuds.companion.disambiguatedLabels
import io.github.librebuds.protocol.profile.Profile
import io.github.librebuds.state.BudsState
import io.github.librebuds.state.DEMO_ADDRESS
import io.github.librebuds.state.DEMO_NAME
import io.github.librebuds.state.LinkState
import io.github.librebuds.state.batterySummaryNoBreak

/**
 * One pair of FreeBuds the app can show, with what is known about it right now. [label] is what the
 * list shows (it may add the address to [name] when another pair shares the same name); [name] is the
 * plain Bluetooth name, used as the device screen title. [connected] is the real Bluetooth state
 * toward the phone (ACL, A2DP or headset), or the controller's link for the pair it holds; the list
 * shows only connected pairs. [battery] is only set while [connected], so a reading never passes for live.
 */
data class PairRow(
    val address: String,
    val name: String,
    val model: String?,
    val connected: Boolean,
    val battery: String?,
    val label: String = name,
    /** The profile's `art` shape, which picks the product image when there is no [profileId] override. */
    val art: String = "generic",
    /** The profile id, which picks a model-specific product image when one exists (see ProductArt). */
    val profileId: String? = null,
    /** The colour variant of this very pair, live or last known (see [variantOf]). */
    val variant: Int? = null,
)

/** The colour variant of the pair at [address]: what the controller holds for it, else the last known one. */
fun variantOf(address: String, detection: Detection, state: BudsState): Int? =
    state.subModelId?.takeIf { address.equals(state.address, ignoreCase = true) } ?: detection.variants[address.uppercase()]

/**
 * The list, like LibrePods: only the FreeBuds connected right now (to the phone, or through the
 * controller's live link), after the demo earbuds when [showDemo]. Paired but absent
 * FreeBuds are not listed; with none connected the list is empty. The most recently connected comes
 * first ([Detection.lastConnectedAt]), then by name, then by address, so the order never jumps around
 * between reads. Two paired FreeBuds with the same name get the address appended to their label so
 * they are tellable apart.
 */
fun pairRows(
    detection: Detection,
    state: BudsState,
    showDemo: Boolean,
    profileOf: (String) -> Profile?,
): List<PairRow> {
    fun row(
        address: String,
        name: String,
        model: String?,
        audioUp: Boolean,
        label: String = name,
        art: String = "generic",
        profileId: String? = null,
    ): PairRow {
        val current = address.equals(state.address, ignoreCase = true)
        val connected = audioUp || (current && state.isConnected)
        return PairRow(
            address = address,
            name = name,
            model = model,
            connected = connected,
            battery = state.battery?.takeIf { current && state.isConnected }?.let(::batterySummaryNoBreak),
            label = label,
            art = art,
            profileId = profileId,
            variant = variantOf(address, detection, state),
        )
    }
    val demoProfile = profileOf(state.profileId)
    val demo = if (showDemo) {
        listOf(row(DEMO_ADDRESS, DEMO_NAME, demoProfile?.name, audioUp = false, art = demoProfile?.art ?: "generic", profileId = demoProfile?.id))
    } else {
        emptyList()
    }
    val labels = disambiguatedLabels(detection.buds)
    val lastConnectedAt = detection.lastConnectedAt
    val detected = detection.buds.map {
        val profile = profileOf(it.profileId)
        row(it.address, it.name, it.model, detection.isConnected(it.address), labels.getValue(it.address), profile?.art ?: "generic", profile?.id)
    }.filter { it.connected }.sortedWith(
        compareByDescending<PairRow> { lastConnectedAt[it.address.uppercase()] ?: Long.MIN_VALUE }
            .thenBy { it.label.lowercase() }
            .thenBy { it.address.uppercase() }
    )
    return demo + detected
}

/**
 * The listed pair Settings links through the companion dialog, by address, or null with an empty list:
 * the one the controller holds with a live or pending link, else the most recently connected
 * ([lastConnectedAt], by uppercase address); a connected row wins over the demo row. Ties fall back to
 * the order of [pairs].
 */
fun chooseStartPair(pairs: List<PairRow>, lastConnectedAt: Map<String, Long>, state: BudsState): String? {
    val candidates = pairs.filter { it.connected }.ifEmpty { pairs }
    if (candidates.isEmpty()) return null
    val held = state.address?.takeIf { state.link != LinkState.DISCONNECTED }
    candidates.firstOrNull { it.address.equals(held, ignoreCase = true) }?.let { return it.address }
    return candidates.newest(lastConnectedAt).address
}

/**
 * A paired pair of FreeBuds for when none is listed (nothing connected): the one the controller used
 * last ([state] survives restarts), else the most recently connected, else the first by name. Settings
 * may still link it through the companion dialog, and a notification tap on a cold start finds it
 * before the first detection read has seen the link.
 */
fun lastUsedPaired(buds: List<DetectedBuds>, lastConnectedAt: Map<String, Long>, state: BudsState): DetectedBuds? {
    if (buds.isEmpty()) return null
    buds.firstOrNull { it.address.equals(state.address, ignoreCase = true) }?.let { return it }
    return buds.maxWithOrNull(compareBy<DetectedBuds> { lastConnectedAt[it.address.uppercase()] ?: Long.MIN_VALUE }.thenByDescending { buds.indexOf(it) })
}

/**
 * The pair to open on top of the list when the app starts, or null to stay on the list: only
 * [launchAddress], when the app was opened for a pair (notification, island) that is still known.
 * A plain start always shows the list.
 */
fun startPair(pairs: List<PairRow>, launchAddress: String? = null): PairRow? =
    launchAddress?.let { address -> pairs.firstOrNull { it.address.equals(address, ignoreCase = true) } }

/** The entry with the newest connect time; the first listed among equals (and among never connected). */
private fun List<PairRow>.newest(lastConnectedAt: Map<String, Long>): PairRow {
    var best = first()
    var bestAt = lastConnectedAt[best.address.uppercase()] ?: Long.MIN_VALUE
    for (row in drop(1)) {
        val at = lastConnectedAt[row.address.uppercase()] ?: Long.MIN_VALUE
        if (at > bestAt) {
            best = row
            bestAt = at
        }
    }
    return best
}

/** The list row's subtitle: the model, plus the battery while connected. Kept as a plain function so it is unit testable. */
fun pairDescriptionText(model: String, battery: String?): String =
    listOfNotNull(model, battery).joinToString(" · ")
