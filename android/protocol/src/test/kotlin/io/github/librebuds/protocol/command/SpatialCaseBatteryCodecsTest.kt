// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.protocol.command

import io.github.librebuds.protocol.Packet
import io.github.librebuds.protocol.frame.FrameReassembler
import io.github.librebuds.protocol.frame.RxEvent
import io.github.librebuds.protocol.util.hexToBytes
import io.github.librebuds.protocol.util.toHex
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** Spatial audio, voice prompt language writes, charging case tone and battery charge cycles. */
class SpatialCaseBatteryCodecsTest {
    private fun hex(packet: Packet): String = packet.toPayload().toHex()

    private fun payload(hex: String): Packet = Packet.fromPayload(hex.hexToBytes())!!

    private fun captured(frame: String): Packet {
        val event = FrameReassembler().feed(frame.hexToBytes()).single() as RxEvent.Payload
        return Packet.fromPayload(event.bytes)!!
    }

    @Test
    fun spatialAudioFrames() {
        assertEquals("2B B4 01 01 18 02 00 03 00", hex(FeatureSwitch.read(Feature.SPATIAL_AUDIO)))
        assertEquals("2B B4 01 01 18 02 01 02", hex(FeatureSwitch.write(Feature.SPATIAL_AUDIO, FeatureSwitch.SPATIAL_FIXED)))
        assertEquals("2B B4 01 01 18 02 01 01", hex(FeatureSwitch.write(Feature.SPATIAL_AUDIO, FeatureSwitch.SPATIAL_HEAD_TRACKING)))
        assertEquals("2B B4 01 01 18 03 01 03", hex(FeatureSwitch.writeField(Feature.SPATIAL_AUDIO, FeatureSwitch.SPATIAL_ROOM, 3)))
        assertEquals(FeatureState(0x18, state = 2, first = 1), FeatureSwitch.parseState(payload("2B B4 01 01 18 02 01 02 03 01 01")))
    }

    @Test
    fun spatialAudioIsOfferedOnlyWithModeAndRoomInTheAnswer() {
        val both = FeatureSwitch.parseAbilities(payload("2B B3 01 01 00 07 01 01 16 02 00 03"))!!
        assertTrue(both.offers(Feature.SPATIAL_AUDIO))
        assertTrue(both.offers(Feature.SINGLE_BUD_ANC))
        // The vendor app ignores a one-byte entry for this feature.
        val short = FeatureSwitch.parseAbilities(payload("2B B3 01 01 00 07 01 01 16 01 00"))!!
        assertFalse(short.offers(Feature.SPATIAL_AUDIO))
        assertTrue(short.offers(Feature.SINGLE_BUD_ANC))
    }

    @Test
    fun languageReplyFromRealEarbudsLeavesOutTheCurrentLanguage() {
        // The same 0C/02 reply came from FreeBuds 5, 6 and Pro 3: a list, and no TLV 1.
        val reply = captured("5A 00 13 00 0C 02 03 0B 7A 68 2D 43 4E 2C 65 6E 2D 47 42 04 01 01 EE A7")
        assertEquals(LanguageInfo(null, listOf("zh-CN", "en-GB")), VoiceLanguage.parse(reply))
    }

    @Test
    fun languageListStopsAtTheFirstZeroByte() {
        assertEquals(listOf("zh-CN", "en-GB"), VoiceLanguage.parse(payload("0C 02 03 0E 7A 68 2D 43 4E 2C 65 6E 2D 47 42 00 41 42"))!!.supported)
    }

    @Test
    fun languageWriteAndItsStatus() {
        assertEquals("0C 01 01 05 65 6E 2D 47 42", hex(VoiceLanguage.write("en-GB")))
        assertThrows<IllegalArgumentException> { VoiceLanguage.write("") }
        assertThrows<IllegalArgumentException> { VoiceLanguage.write("język") }
        assertEquals(true, VoiceLanguage.parseAck(payload("0C 01 7F 04 00 01 86 A0")))
        assertEquals(false, VoiceLanguage.parseAck(payload("0C 01 7F 04 00 01 86 A3")))
        assertNull(VoiceLanguage.parseAck(payload("0C 01 01 01 00")), "no status record")
        assertNull(VoiceLanguage.parseAck(payload("0C 02 7F 04 00 01 86 A0")), "another command")
    }

    @Test
    fun caseToneFrames() {
        assertEquals("2B B1 02 00 03 00", hex(CaseTone.read()))
        assertEquals("2B B1 01 01 01", hex(CaseTone.write(true)))
        assertEquals("2B B1 01 01 00", hex(CaseTone.write(false)))
        assertEquals(CaseToneState(supported = true, enabled = true), CaseTone.parse(payload("2B B1 02 01 01 03 01 01")))
        assertEquals(CaseToneState(supported = true, enabled = false), CaseTone.parse(payload("2B B1 02 01 00 03 01 01")))
        assertEquals(CaseToneState(supported = true, enabled = null), CaseTone.parse(payload("2B B1 02 01 02 03 01 01")), "2 = not known")
        assertEquals(CaseToneState(supported = false, enabled = false), CaseTone.parse(payload("2B B1 02 01 00 03 01 00")))
        assertNull(CaseTone.parse(payload("2B B1 7F 04 00 01 86 A3")), "a refused write says nothing about the state")
        assertNull(CaseTone.parse(payload("2B B4 02 01 01 03 01 01")))
    }

    @Test
    fun bothEarbudsInTheCase() {
        assertEquals("2B 25 03 00", hex(CaseTone.inCaseQuery()))
        // Captured from FreeBuds Pro 3.
        assertEquals(false, CaseTone.parseInCase(captured("5A 00 0F 00 2B 25 01 01 00 02 01 00 03 01 00 04 01 00 36 3F")))
        assertEquals(true, CaseTone.parseInCase(payload("2B 25 03 01 01 04 01 01")))
        assertEquals(false, CaseTone.parseInCase(payload("2B 25 03 01 01 04 01 00")))
        // FreeBuds 5 answers with the in-ear fields alone.
        assertNull(CaseTone.parseInCase(captured("5A 00 09 00 2B 25 01 01 00 02 01 00 DA 6A")))
    }

    @Test
    fun batteryCycles() {
        assertEquals("2B B4 01 01 0D 02 00", hex(BatteryCycles.read()))
        val serials = "04 10 " + "41 ".repeat(16) + "05 10 " + "42 ".repeat(16).trim()
        val reply = payload("2B B4 01 01 0D 02 02 2C 01 03 02 05 00 $serials")
        assertEquals(CycleCounts(left = 300, right = 5), BatteryCycles.parse(reply), "least significant byte first")
        assertTrue(BatteryCycles.answers(reply))
        assertEquals(CycleCounts(left = 7, right = null), BatteryCycles.parse(payload("2B B4 01 01 0D 02 02 07 00")))
        assertNull(BatteryCycles.parse(payload("2B B4 01 01 0D 02 01 07")), "a count has two bytes")
        assertNull(BatteryCycles.parse(payload("2B B4 01 01 0D 02 02 FF FF 03 02 FF FF")))
        assertNull(BatteryCycles.parse(payload("2B B4 01 01 18 02 02 07 00")), "another feature")
        assertTrue(BatteryCycles.answers(payload("2B B4 7F 04 00 01 86 A3")), "a refusal ends the wait")
        assertFalse(BatteryCycles.answers(payload("2B B4 01 01 05 02 01 01")))
    }
}
