// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.ui.components

import io.github.librebuds.popup.ArtVariant
import io.github.librebuds.popup.PopupVideos
import io.github.librebuds.popup.artFor
import io.github.librebuds.ui.model.BatteryPart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ColourVariantsTest {
    /** Every colour each model is sold in, as its resource list names them, and the ones today's standard picture shows. */
    private val sold = mapOf(
        "freebuds-3" to listOf(0x00, 0x01, 0x02),
        "freebuds-4" to listOf(0x00, 0x01, 0x02),
        "freebuds-5" to listOf(0x00, 0x01, 0x02, 0x06, 0x09, 0x10),
        "freebuds-6" to listOf(0x01, 0x02, 0x07, 0x17),
        "freebuds-pro-2" to listOf(0x01, 0x0E, 0x10),
        "freebuds-pro-3" to listOf(0x00, 0x01, 0x04, 0x05, 0x14),
        "freebuds-pro-4" to listOf(0x01, 0x04, 0x14, 0x16, 0x18),
        "freebuds-pro-5" to listOf(0x01, 0x07, 0x0E, 0x14, 0x17, 0x18),
    )
    private val standard = mapOf("freebuds-3" to setOf(0x00), "freebuds-4" to setOf(0x00), "freebuds-5" to setOf(0x01, 0x02, 0x06))
    private val parts = listOf(BatteryPart.LEFT, BatteryPart.RIGHT, BatteryPart.CASE)
    private val fake = ColourArt(left = 1, right = 2, case = 3, thumbnail = 4, clipLight = 5, clipDark = 6)
    private val res = generateSequence(File("").absoluteFile) { it.parentFile }.map { File(it, "app/src/main/res") }.first { it.isDirectory }

    @Test
    fun aListedColourWinsAndAnyOtherFallsBack() {
        val table = mapOf("freebuds-6" to mapOf(2 to fake))
        assertEquals(fake, ColourVariants.find("freebuds-6", 2, table))
        for ((id, variant) in listOf("freebuds-6" to 1, "freebuds-6" to null, "freebuds-6" to -1, "freebuds-5" to 2, null to 2)) {
            assertNull(ColourVariants.find(id, variant, table))
        }
        assertEquals(5 to 6, artFor("freebuds-6", "round", variant = 2, colours = table).let { it.videoLight to it.videoDark })
        assertEquals(PopupVideos.clips["freebuds-6"], artFor("freebuds-6", "round", variant = 7, colours = table).let { it.videoLight to it.videoDark })
        // A model without any clip keeps its drawing whatever colour it reports.
        assertEquals(ArtVariant.VECTOR, artFor("freebuds-7", "generic", variant = 2, colours = table).variant)
    }

    @Test
    fun everySoldColourShowsItsOwnPicturesOrTheStandardOnes() {
        for ((id, variants) in sold) for (variant in variants) {
            val own = ColourVariants.table[id]?.get(variant)
            val drawn = parts.map { ProductArt.part(it, "round", id, variant) } + ProductArt.thumbnail("round", id, variant)
            val expected = own?.let { listOf(it.left, it.right, it.case, it.thumbnail) }
                ?: (parts.map { ProductArt.part(it, "round", id) } + ProductArt.thumbnail("round", id))
            assertEquals("$id %02X".format(variant), expected, drawn)
            assertTrue(drawn.all { it != 0 })
            assertEquals(ArtVariant.VIDEO, artFor(id, "round", variant = variant).variant)
        }
    }

    @Test
    fun unknownColoursAndModelsNeverLeaveASlotEmpty() {
        for (variant in listOf(null, -1, 0x7F, 0xFF)) {
            for (part in parts) {
                assertEquals(ProductArt.part(part, "stem", "freebuds-pro-4"), ProductArt.part(part, "stem", "freebuds-pro-4", variant))
                assertEquals(ProductArt.part(part, "stem"), ProductArt.part(part, "stem", "freebuds-se", variant))
            }
            assertEquals(ProductArt.thumbnail("round"), ProductArt.thumbnail("round", null, variant))
        }
    }

    @Test
    fun theTableListsOnlySoldColoursTheStandardPictureDoesNotShow() {
        for ((id, colours) in ColourVariants.table) {
            assertTrue(id, sold.getValue(id).containsAll(colours.keys))
            assertEquals(id, emptySet<Int>(), colours.keys intersect (standard[id] ?: setOf(0x01)))
        }
        // No picture is used twice: a copied entry with a name left unchanged would show up here.
        val all = ColourVariants.table.values.flatMap { it.values }.flatMap { listOf(it.left, it.right, it.case, it.thumbnail, it.clipLight, it.clipDark) }
        assertEquals(all.size, all.toSet().size)
    }

    /** The files of a colour and its table entry come together: all ten files, and none without an entry. */
    @Test
    fun theTableMatchesTheFilesInTheApp() {
        val suffixed = Regex("(?:battery_bud_left|battery_bud_right|battery_case|thumb_buds|popup)_(freebuds_(?:pro_)?[0-9]_[0-9a-f]{2})(?:_light|_dark)?")
        val files = listOf("drawable-nodpi", "drawable-night-nodpi", "raw").flatMap { dir ->
            File(res, dir).listFiles().orEmpty().mapNotNull { file -> suffixed.matchEntire(file.nameWithoutExtension)?.groupValues?.get(1) }
        }.groupingBy { it }.eachCount()
        val listed = ColourVariants.table.flatMap { (id, colours) -> colours.keys.map { "${id.replace('-', '_')}_%02x".format(it) } }
        assertEquals(listed.associateWith { 10 }, files)
    }
}
