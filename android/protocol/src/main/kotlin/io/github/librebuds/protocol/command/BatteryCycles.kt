// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.protocol.command

import io.github.librebuds.protocol.Packet
import io.github.librebuds.protocol.tlv.Tlv
import io.github.librebuds.protocol.util.u8

/** Charge cycles of each earbud's battery; null for a side that was not reported. */
data class CycleCounts(val left: Int?, val right: Int?)

/**
 * Battery charge cycles, read-only: feature key 0D of the generic switch command, TLV 2 left and
 * TLV 3 right, two bytes each, least significant first. The answer also carries the batteries' serial
 * numbers (TLV 4 and 5), which are deliberately not parsed.
 */
object BatteryCycles {
    private const val KEY = 0x0D
    private const val NO_VALUE = 0xFFFF

    fun read(): Packet = Packet(FeatureSwitch.SWITCH, listOf(Tlv.of(1, KEY), Tlv.empty(2)))

    fun parse(packet: Packet): CycleCounts? {
        if (!isCycles(packet)) return null
        fun count(type: Int) = packet.find(type)?.takeIf { it.size == 2 }?.let { it[0].u8() or (it[1].u8() shl 8) }?.takeIf { it != NO_VALUE }
        return CycleCounts(count(2), count(3)).takeIf { it.left != null || it.right != null }
    }

    /** The answer to [read]: the counts, or a refusal, which names no key. */
    fun answers(packet: Packet): Boolean = isCycles(packet) || (packet.id == FeatureSwitch.SWITCH && Status.isUnsupported(packet))

    private fun isCycles(packet: Packet) = FeatureSwitch.parseState(packet)?.key == KEY
}
