// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.protocol.command

import io.github.librebuds.protocol.CommandId
import io.github.librebuds.protocol.Packet
import io.github.librebuds.protocol.tlv.Tlv

/** [current] voice-prompt language tag, and the [supported] list reported by the device. */
data class LanguageInfo(val current: String?, val supported: List<String>)

/**
 * Voice prompt language. Read with 0C/02 (TLV 1 = current language tag, which many earbuds leave out,
 * TLV 3 = comma-separated list of the tags they have); write with 0C/01 (TLV 1 = the tag in ASCII),
 * answered with a [Status] record. Only tags from the reported list may be written.
 */
object VoiceLanguage {
    val GET = CommandId(0x0C, 0x02)
    val SET = CommandId(0x0C, 0x01)

    fun read(): Packet = Packet.read(GET, 1, 2, 3)

    fun write(tag: String): Packet {
        require(tag.isNotEmpty() && tag.all { it in '!'..'~' }) { "Not a language tag" }
        return Packet(SET, listOf(Tlv(1, tag.toByteArray(Charsets.US_ASCII))))
    }

    /** True for a success status, false for another one, null when [packet] is not the write's status. */
    fun parseAck(packet: Packet): Boolean? {
        if (packet.id != SET) return null
        return Status.of(packet)?.let { it == Status.SUCCESS }
    }

    fun parse(packet: Packet): LanguageInfo? {
        if (packet.id != GET) return null
        val current = packet.find(1)?.let { text(it) }
        val supported = packet.find(3)?.let { text(it) }
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()
        return LanguageInfo(current = current, supported = supported)
    }

    private fun text(value: ByteArray): String? =
        value.toString(Charsets.UTF_8).substringBefore('\u0000').trim().takeIf { it.isNotEmpty() }
}
