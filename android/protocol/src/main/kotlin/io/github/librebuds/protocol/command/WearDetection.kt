// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.protocol.command

import io.github.librebuds.protocol.CommandId
import io.github.librebuds.protocol.Packet
import io.github.librebuds.protocol.tlv.Tlv
import io.github.librebuds.protocol.util.u8

/** Which earbuds are worn. An earbud held in the hand can count as worn: the sensor reacts to skin. */
data class WornEarbuds(val left: Boolean, val right: Boolean) {
    /** At least one earbud is worn. */
    val any: Boolean get() = left || right
}

/**
 * Wear (in-ear) detection toggle. Read with 2B/11 (reply TLV 1 = 0/1), write with 2B/10
 * (TLV 1 = 0/1). Which earbuds are worn is a separate command, 2B/25: the earbuds answer
 * [readWorn] with it, and some models also push it when it changes (see [parseWorn]).
 */
object WearDetection {
    val GET = CommandId(0x2B, 0x11)
    val SET = CommandId(0x2B, 0x10)
    val WORN = CommandId(0x2B, 0x25)
    private val LEGACY_REPORT = CommandId(0x2B, 0x03)

    fun read(): Packet = Packet.read(GET, 1)

    fun write(enabled: Boolean): Packet = Packet(SET, listOf(Tlv.of(1, if (enabled) 1 else 0)))

    fun parse(packet: Packet): Boolean? {
        if (packet.id != GET) return null
        val value = packet.find(1)?.takeIf { it.size == 1 } ?: return null
        return value[0].u8() != 0
    }

    fun readWorn(): Packet = Packet.read(WORN, 1, 2)

    /** TLV 1 = left worn, TLV 2 = right worn; TLV 3 and 4 (left and right in the case) are not used. Null without both worn flags. */
    fun parseWorn(packet: Packet): WornEarbuds? {
        if (packet.id != WORN) return null
        fun flag(type: Int) = packet.find(type)?.takeIf { it.size == 1 }?.let { it[0].u8() == 1 }
        return WornEarbuds(left = flag(1) ?: return null, right = flag(2) ?: return null)
    }

    /**
     * SPEC-GAP: TLV 8 or 9 of 2B/03. That command is a noise control report whose documented fields are
     * TLV 1 to 6; other clients take TLV 8 and 9 for the worn state of older models. FreeBuds 5 sent
     * them as two frames, so one frame may not speak for both earbuds. It therefore only says that
     * something about wearing was reported: ask with [readWorn], and use the value only when that is
     * not answered.
     */
    fun parseLegacyReport(packet: Packet): Boolean? {
        if (packet.id != LEGACY_REPORT) return null
        val value = (packet.find(8) ?: packet.find(9))?.takeIf { it.size == 1 } ?: return null
        return value[0].u8() != 0
    }
}
