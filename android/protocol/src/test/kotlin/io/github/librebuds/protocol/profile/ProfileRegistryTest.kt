// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.protocol.profile

import io.github.librebuds.protocol.repoRoot
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

class ProfileRegistryTest {
    private val registry: ProfileRegistry by lazy {
        val files = File(repoRoot(), "profiles").listFiles { f -> f.extension == "json" }!!.sortedBy { it.name }
        ProfileRegistry.fromJson(files.map { it.readText() })
    }

    @Test
    fun loadsAllRepositoryProfiles() {
        assertTrue(registry.profiles.size >= 30, "expected the generated catalog, got ${registry.profiles.size}")
    }

    @Test
    fun repositoryProfilesHaveUniqueIdsAndIdentifiers() {
        fun duplicates(values: List<String>) = values.groupBy { it.uppercase() }.filterValues { it.size > 1 }.keys
        assertEquals(emptySet<String>(), duplicates(registry.profiles.map { it.id }))
        assertEquals(emptySet<String>(), duplicates(registry.profiles.flatMap { it.match.sku }))
        assertEquals(emptySet<String>(), duplicates(registry.profiles.flatMap { it.match.modelId }))
    }

    @Test
    fun matchesBySkuFirst() {
        val profile = registry.match(sku = "BTFT0020", modelId = "000149", btName = "whatever")
        assertEquals("freebuds-6", profile.id)
        assertEquals("2026-09-29", profile.verifiedOn("anc"))
    }

    @Test
    fun matchesModelIdCaseInsensitively() {
        assertEquals("freebuds-pro-3", registry.match(modelId = "000149").id)
        assertEquals("freebuds-6", registry.match(modelId = "000161").id)
        assertEquals("freebuds-5", registry.match(modelId = "000141").id)
        assertEquals("freebuds-5i", registry.match(modelId = "00013d").id)
    }

    @Test
    fun matchesExactBluetoothNameLast() {
        assertEquals("freebuds-pro-5", registry.match(btName = "HUAWEI FreeBuds Pro 5").id)
    }

    @Test
    fun unknownDeviceGetsGenericProfile() {
        val profile = registry.match(sku = "NOPE", modelId = "FFFFFF", btName = "Renamed buds")
        assertEquals("generic", profile.id)
        assertTrue(profile.supports("battery"))
        assertTrue(profile.supports("anc"))
        assertNull(profile.verifiedOn("anc"))
        assertFalse(profile.supports("multipoint"))
    }

    @Test
    fun unverifiedCapabilityReportsNull() {
        assertNull(registry.profiles.first { it.id == "freebuds-7" }.verifiedOn("anc"))
    }

    /**
     * Capabilities of the tested models that no real earbuds have confirmed yet. Remove an entry
     * once its model confirmed it and the profile carries the date.
     */
    private val notYetConfirmed = mapOf(
        "freebuds-5" to setOf("spatialAudio", "languageWrite"),
        "freebuds-6" to setOf("spatialAudio", "languageWrite", "caseTone", "batteryCycles"),
        "freebuds-pro-2" to setOf("spatialAudio", "languageWrite"),
        "freebuds-pro-3" to setOf("spatialAudio", "languageWrite", "caseTone"),
        "freebuds-pro-4" to setOf("spatialAudio", "languageWrite", "caseTone", "batteryCycles"),
        "freebuds-pro-5" to setOf("spatialAudio", "languageWrite", "caseTone", "batteryCycles"),
    )

    /**
     * Only models tried with real earbuds may claim verification; every other profile stays unverified.
     * FreeBuds Neo was tried with the Windows client only, and just the capabilities listed here held.
     */
    @Test
    fun onlyTestedModelsClaimVerification() {
        val tested = setOf(
            "freebuds-3", "freebuds-4", "freebuds-5", "freebuds-6",
            "freebuds-pro-2", "freebuds-pro-3", "freebuds-pro-4", "freebuds-pro-5",
        )
        val partlyTested = mapOf("freebuds-neo" to setOf("battery", "anc", "gestures", "equalizer"))
        for (profile in registry.profiles) {
            for (capability in profile.capabilities.keys) {
                val confirmed = capability in partlyTested[profile.id].orEmpty() ||
                    profile.id in tested && capability !in notYetConfirmed[profile.id].orEmpty()
                assertEquals(confirmed, profile.verifiedOn(capability) != null, "${profile.id}: $capability")
            }
        }
        for ((id, capabilities) in notYetConfirmed) {
            val listed = registry.profiles.first { it.id == id }.capabilities.keys
            assertEquals(emptySet<String>(), capabilities - listed, "$id: listed here but not in the profile")
        }
    }

    @Test
    fun ignoresUnknownJsonKeys() {
        val r = ProfileRegistry.fromJson(listOf("""{"id":"x","name":"X","future":1,"capabilities":{"anc":{"verified":null}}}"""))
        assertEquals("x", r.profiles.single().id)
    }

    /**
     * Every gesture sub-key a target profile lists carries an `options` map (plus `inCallOptions`
     * when it declares `inCall`), and every `equalizer`/`soundQuality` block carries its own
     * options map. Option keys are the signed device codes the controller compares against, so
     * they must all parse as integers.
     *
     * Capabilities carry the date of the round that confirmed them on that model.
     */
    @Test
    fun targetProfilesDeclareSettingTables() {
        val targetIds = listOf(
            "freebuds-6",
            "freebuds-5",
            "freebuds-pro-2",
            "freebuds-pro-3",
            "freebuds-pro-4",
            "freebuds-pro-5",
            "freebuds-4",
        )
        val gestureSubKeys = listOf("doubleTap", "tripleTap", "longPress", "noiseCycle", "swipe")

        // Swept on real hardware in round 2 (2026-09-29).
        val sweptInRound2 = mapOf(
            "freebuds-6" to setOf("battery", "anc", "wear", "gestures", "equalizer", "multipoint", "language"),
            "freebuds-5" to setOf("battery", "anc", "wear", "gestures", "equalizer", "multipoint", "language"),
            "freebuds-pro-3" to setOf("battery", "anc", "wear", "gestures", "equalizer", "multipoint", "language"),
            "freebuds-pro-2" to setOf("battery", "anc"),
        )
        // Confirmed on a FreeBuds Pro 5 on 2026-10-03: every write acknowledged and read back.
        val confirmedOnPro5 = setOf("wear", "gestures", "equalizer", "lowLatency")
        val newCapabilities = listOf("wear", "gestures", "equalizer", "lowLatency", "soundQuality", "multipoint", "language")

        fun assertOptions(id: String, label: String, value: JsonElement?) {
            val options = value as? JsonObject
            assertTrue(options != null, "$id: $label has no options object")
            assertTrue(options!!.isNotEmpty(), "$id: $label options is empty")
            for (key in options.keys) assertTrue(key.toIntOrNull() != null, "$id: $label option key '$key' is not an int")
        }

        for (id in targetIds) {
            val profile = registry.profiles.first { it.id == id }

            val confirmed = sweptInRound2[id].orEmpty()
            for (capability in newCapabilities) {
                if (!profile.supports(capability)) continue
                if (id == "freebuds-5" && capability == "soundQuality") {
                    // Smart HD writes confirmed on FreeBuds 5 (2B/A2 status 100000, 2B/A3 TLV 2 followed).
                    assertEquals("2026-10-02", profile.verifiedOn(capability), "$id: $capability was confirmed on 2026-10-02")
                } else if (id == "freebuds-pro-5" && capability in confirmedOnPro5) {
                    assertEquals("2026-10-03", profile.verifiedOn(capability), "$id: $capability was confirmed on 2026-10-03")
                } else if (capability in confirmed) {
                    assertEquals("2026-09-29", profile.verifiedOn(capability), "$id: $capability was confirmed in round 2")
                } else {
                    // The rest was confirmed on every target model with the released app (test.20).
                    assertEquals("2026-12-26", profile.verifiedOn(capability), "$id: $capability was confirmed on 2026-12-26")
                }
            }

            val gestures = profile.capabilities["gestures"]
            assertTrue(gestures != null, "$id: expected a gestures capability")
            for (key in gestureSubKeys) {
                val entry = gestures!![key] as? JsonObject ?: continue
                assertOptions(id, "gestures.$key", entry["options"])
                val declaresInCall = (entry["inCall"] as? JsonPrimitive)?.booleanOrNull == true
                if (declaresInCall) assertOptions(id, "gestures.$key.inCallOptions", entry["inCallOptions"])
            }

            profile.capabilities["equalizer"]?.let { assertOptions(id, "equalizer.presets", it["presets"]) }
            profile.capabilities["soundQuality"]?.let { assertOptions(id, "soundQuality.options", it["options"]) }
        }

        // Settings follow the vendor app's per-model device page (2026-10-02).
        val freebuds4 = registry.profiles.first { it.id == "freebuds-4" }
        assertTrue(freebuds4.supports("equalizer"), "freebuds-4: the vendor app shows the equalizer")
        assertFalse(freebuds4.supports("multipoint"), "freebuds-4: the vendor app has no dual-connect page")
        assertFalse(freebuds4.supports("lowLatency"), "freebuds-4: the vendor app has no low-latency row")
        assertFalse(freebuds4.supports("soundQuality"), "freebuds-4: the vendor app has no sound-quality switch")
        assertEquals(setOf("verified", "doubleTap", "longPress"), freebuds4.capabilities.getValue("gestures").keys)
    }

    private fun gestureEntry(id: String, key: String): JsonObject? =
        registry.profiles.first { it.id == id }.capabilities.getValue("gestures")[key] as? JsonObject

    private fun codes(entry: JsonObject?, table: String): List<Int> = (entry?.get(table) as? JsonObject)?.keys?.map { it.toInt() }.orEmpty()

    @Test
    fun freebuds5GesturesMatchTheVendorApp() {
        assertEquals(listOf(1, 2, 7, 0, -1), codes(gestureEntry("freebuds-5", "doubleTap"), "options"))
        assertEquals(listOf(0, -1), codes(gestureEntry("freebuds-5", "doubleTap"), "inCallOptions"))
        assertEquals(listOf(2, 7, -1), codes(gestureEntry("freebuds-5", "tripleTap"), "options"))
        assertEquals(listOf(3, -1), codes(gestureEntry("freebuds-5", "longPress"), "options"))
        assertEquals(listOf(15), codes(gestureEntry("freebuds-5", "longPress"), "hiddenOptions"))
        assertEquals(listOf(0, -1), codes(gestureEntry("freebuds-5", "longPress"), "inCallOptions"))
        assertNull(gestureEntry("freebuds-5", "noiseCycle"))
        assertEquals(listOf(0, -1), codes(gestureEntry("freebuds-5", "swipe"), "options"))
    }

    /** Neither has noise control, wear detection or multipoint; whether they can ring an earbud is not known, so it is not listed. */
    @Test
    fun lowEndModelsListOnlyWhatTheVendorAppOffers() {
        val expected = setOf("battery", "gestures", "equalizer", "lowLatency")
        for ((id, modelId, name) in listOf(Triple("freebuds-a1", "00018D", "HUAWEI FreeBuds A1"), Triple("freebuds-se-3", "00015B", "HUAWEI FreeBuds SE 3"))) {
            assertEquals(id, registry.match(modelId = modelId).id)
            val profile = registry.match(btName = name)
            assertEquals(id, profile.id)
            assertEquals(expected, profile.capabilities.keys, id)
            assertTrue(expected.all { profile.verifiedOn(it) == null }, id)
            assertFalse(profile.customEqualizer(), id)
            assertEquals(listOf(0, -1), codes(gestureEntry(id, "doubleTap"), "inCallOptions"))
            assertEquals(listOf(2, 7, -1), codes(gestureEntry(id, "tripleTap"), "options"))
            assertEquals(listOf(0, -1), codes(gestureEntry(id, "longPress"), "inCallOptions"))
        }
        assertEquals(listOf(1, 2, 7, 0, -1), codes(gestureEntry("freebuds-a1", "doubleTap"), "options"))
        // The vendor app hides the assistant on the SE 3, and the A1's press and hold works in calls only.
        assertEquals(listOf(1, 2, 7, -1), codes(gestureEntry("freebuds-se-3", "doubleTap"), "options"))
        assertEquals(listOf(0), codes(gestureEntry("freebuds-se-3", "doubleTap"), "hiddenOptions"))
        assertEquals(emptyList<Int>(), codes(gestureEntry("freebuds-a1", "longPress"), "options"))
        assertEquals(listOf(18, 19, -1), codes(gestureEntry("freebuds-se-3", "longPress"), "options"))
    }

    @Test
    fun pinchModelsHaveNoTapGesturesTheyDoNotShow() {
        assertNull(gestureEntry("freebuds-pro-3", "doubleTap"))
        assertNull(gestureEntry("freebuds-pro-3", "tripleTap"))
        assertNull(gestureEntry("freebuds-pro-2", "doubleTap"))
        assertEquals(listOf(10, 0, -1), codes(gestureEntry("freebuds-pro-3", "longPress"), "options"))
        assertEquals(listOf(1, 2, 3, 4), codes(gestureEntry("freebuds-pro-3", "noiseCycle"), "options"))
        val pro5DoubleTap = gestureEntry("freebuds-pro-5", "doubleTap")
        assertEquals(true, (pro5DoubleTap?.get("bothSides") as? JsonPrimitive)?.booleanOrNull)
        assertEquals(listOf(1, -1), codes(pro5DoubleTap, "options"))
    }

    @Test
    fun freebudsNeoOffersOnlyWhatTheEarbudsConfirmed() {
        val neo = registry.match(sku = "BTFT0029")
        assertEquals("freebuds-neo", neo.id)
        assertEquals(setOf("battery", "anc", "wear", "gestures", "equalizer", "multipoint"), neo.capabilities.keys)
        for (capability in listOf("battery", "anc", "gestures", "equalizer")) assertEquals("2026-12-14", neo.verifiedOn(capability), capability)
        assertNull(neo.verifiedOn("wear"), "pausing was not seen")
        assertNull(neo.verifiedOn("multipoint"), "switching it may drop media controls")

        assertEquals(listOf(3, 1, 0, 2), neo.cancellationLevels())
        assertEquals(listOf(2, 1), neo.awarenessModes())
        assertFalse(neo.hasAwarenessLevel())
        assertEquals(listOf(1, 2, 7, 0, -1), codes(gestureEntry("freebuds-neo", "doubleTap"), "options"))
        assertEquals(listOf(0, -1), codes(gestureEntry("freebuds-neo", "doubleTap"), "inCallOptions"))
        assertEquals(listOf(2, 7, -1), codes(gestureEntry("freebuds-neo", "tripleTap"), "options"))
        assertEquals(listOf(10, -1), codes(gestureEntry("freebuds-neo", "longPress"), "options"))
        assertNull(gestureEntry("freebuds-neo", "longPress")?.get("inCall"))
        assertEquals(listOf(1, 2, 3, 4), codes(gestureEntry("freebuds-neo", "noiseCycle"), "options"))
        assertEquals(listOf(0, -1), codes(gestureEntry("freebuds-neo", "swipe"), "options"))
        assertEquals(setOf("1", "5", "2", "3", "9"), (neo.capabilities.getValue("equalizer")["presets"] as JsonObject).keys)
        assertFalse(neo.customEqualizer())
    }
}
