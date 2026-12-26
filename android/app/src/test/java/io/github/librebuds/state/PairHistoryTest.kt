// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.state

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PairHistoryTest {
    @Test
    fun roundTrips() {
        val history = mapOf("AA:BB:CC:DD:EE:FF" to 1_000L, "11:22:33:44:55:66" to 2_000L)
        assertEquals(history, PairHistoryCodec.decode(PairHistoryCodec.encode(history)))
    }

    @Test
    fun malformedEntriesAreSkipped() {
        assertEquals(mapOf("AA:BB:CC:DD:EE:FF" to 5L), PairHistoryCodec.decode("aa:bb:cc:dd:ee:ff=5;garbage;=7;X=notanumber"))
        assertTrue(PairHistoryCodec.decode(null).isEmpty())
        assertTrue(PairHistoryCodec.decode("").isEmpty())
    }

    @Test
    fun recordUppercasesAndReplaces() {
        val history = PairHistoryCodec.record(mapOf("AA:BB:CC:DD:EE:FF" to 1L), "aa:bb:cc:dd:ee:ff", 9L)
        assertEquals(mapOf("AA:BB:CC:DD:EE:FF" to 9L), history)
    }

    @Test
    fun recordKeepsOnlyTheNewestEntries() {
        var history = emptyMap<String, Long>()
        repeat(PairHistoryCodec.MAX_ENTRIES + 4) { i -> history = PairHistoryCodec.record(history, "00:00:00:00:00:%02X".format(i), i.toLong()) }
        assertEquals(PairHistoryCodec.MAX_ENTRIES, history.size)
        assertTrue("00:00:00:00:00:00" !in history)
        assertTrue("00:00:00:00:00:13" in history)
    }

    @Test
    fun colourVariantsAreKeptPerPair() {
        var variants = PairHistoryCodec.recordVariant(emptyMap(), "aa:bb:cc:dd:ee:ff", 0x17)
        variants = PairHistoryCodec.recordVariant(variants, "11:22:33:44:55:66", 0)
        variants = PairHistoryCodec.recordVariant(variants, "AA:BB:CC:DD:EE:FF", 2)
        assertEquals(mapOf("11:22:33:44:55:66" to 0, "AA:BB:CC:DD:EE:FF" to 2), variants)
        val stored = PairHistoryCodec.encode(variants.mapValues { it.value.toLong() })
        assertEquals(variants, PairHistoryCodec.decodeVariants(stored))
    }

    @Test
    fun variantListIsBoundedAndSkipsNonsense() {
        var variants = emptyMap<String, Int>()
        repeat(PairHistoryCodec.MAX_ENTRIES + 4) { i -> variants = PairHistoryCodec.recordVariant(variants, "00:00:00:00:00:%02X".format(i), 1) }
        assertEquals(PairHistoryCodec.MAX_ENTRIES, variants.size)
        assertTrue("00:00:00:00:00:13" in variants)
        assertEquals(mapOf("A" to 255), PairHistoryCodec.decodeVariants("A=255;B=256;C=-1;D=x"))
    }
}
