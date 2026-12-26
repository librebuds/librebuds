// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.protocol.command

import io.github.librebuds.protocol.CommandId
import io.github.librebuds.protocol.Packet
import io.github.librebuds.protocol.tlv.Tlv
import io.github.librebuds.protocol.util.u8

/** [enabled] is null while the earbuds do not know the case's setting. */
data class CaseToneState(val supported: Boolean, val enabled: Boolean?)

/**
 * Charging case sounds on/off, one command (2B/B1) for both directions: a read asks for TLV 2 (1 on,
 * 0 off, 2 not known) and TLV 3 (1 = supported), a write sends TLV 1. The case takes a change only
 * while both earbuds are in it with the lid open, which 2B/25 reports on TLV 3 (left) and 4 (right).
 */
object CaseTone {
    val ID = CommandId(0x2B, 0xB1)
    private val PLACEMENT = CommandId(0x2B, 0x25)
    private const val NOT_KNOWN = 2

    fun read(): Packet = Packet.read(ID, 2, 3)

    fun write(enabled: Boolean): Packet = Packet(ID, listOf(Tlv.of(1, if (enabled) 1 else 0)))

    /** Null for anything but a state answer: a status alone may as well be the reply to a write. */
    fun parse(packet: Packet): CaseToneState? {
        if (packet.id != ID) return null
        val supported = packet.byte(3) ?: return null
        return CaseToneState(supported == 1, packet.byte(2)?.takeIf { it != NOT_KNOWN }?.let { it == 1 })
    }

    fun inCaseQuery(): Packet = Packet.read(PLACEMENT, 3)

    /** Whether both earbuds are in the case; null when the answer does not say. */
    fun parseInCase(packet: Packet): Boolean? {
        if (packet.id != PLACEMENT) return null
        val left = packet.byte(3) ?: return null
        val right = packet.byte(4) ?: return null
        return left == 1 && right == 1
    }

    private fun Packet.byte(type: Int): Int? = find(type)?.takeIf { it.size == 1 }?.get(0)?.u8()
}
