package io.github.librebuds.protocol.command

import io.github.librebuds.protocol.CommandId
import io.github.librebuds.protocol.Packet
import io.github.librebuds.protocol.packetOf
import io.github.librebuds.protocol.repoRoot
import io.github.librebuds.protocol.tlv.Tlv
import io.github.librebuds.protocol.util.hexToBytes
import io.github.librebuds.protocol.util.toHex
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.io.File

class DeviceInfoTest {
    private fun text(type: Int, value: String) = Tlv(type, value.toByteArray(Charsets.UTF_8))

    @Test
    fun requestsTheKnownFields() {
        assertEquals(
            "01 07 01 00 02 00 03 00 04 00 05 00 06 00 07 00 08 00 09 00 0A 00 0F 00 18 00 19 00 1B 00",
            DeviceInfoCommand.request().toPayload().toHex(),
        )
    }

    @Test
    fun parsesFreeBuds6Fields() {
        val reply = Packet(
            CommandId(1, 7),
            listOf(
                text(3, "PLATFORM_A"),
                text(7, "FW 1.0.0.100"),
                text(9, "TESTSERIAL000001"),
                text(15, "BTFT0020"),
                Tlv(27, "66 55 44 33 22 11".hexToBytes()),
            ),
        )
        val info = DeviceInfoCommand.parse(Packet.fromPayload(reply.toPayload())!!)!!
        assertEquals("PLATFORM_A", info.platform)
        assertEquals("FW 1.0.0.100", info.firmware)
        assertEquals("TESTSERIAL000001", info.serial)
        assertEquals("BTFT0020", info.sku)
        assertEquals("11:22:33:44:55:66", info.macAddress)
    }

    @Test
    fun prefersTlv10ForSku() {
        val info = DeviceInfoCommand.parse(Packet(CommandId(1, 7), listOf(text(10, "BTFT0013"), text(15, "OTHER"))))!!
        assertEquals("BTFT0013", info.sku)
    }

    @Test
    fun splitsSkuAndModelIdFromTlv10() {
        // FreeBuds 5 (HCI capture): TLV 10 "<SKU>-<model id>", TLV 15 the bare SKU.
        val info = DeviceInfoCommand.parse(Packet(CommandId(1, 7), listOf(text(10, "BTFT0013-000141"), text(15, "BTFT0013"))))!!
        assertEquals("BTFT0013", info.sku)
        assertEquals("000141", info.modelId)
        assertNull(DeviceInfoCommand.parse(Packet(CommandId(1, 7), listOf(text(15, "BTFT0013"))))!!.modelId)
    }

    /** Replies captured from real earbuds, with the serials and addresses replaced. */
    @Test
    fun readsTheColourVariantFromCapturedReplies() {
        val replies = File(repoRoot(), "test-vectors/round2/device-info.jsonl").readLines().filter { it.isNotBlank() }
            .map { Json.parseToJsonElement(it).jsonObject }
            .associate { it.getValue("model").jsonPrimitive.content to packetOf(it.getValue("hex").jsonPrimitive.content) }
        val variants = replies.mapValues { (_, packet) -> DeviceInfoCommand.parse(packet)!!.subModelId }
        assertEquals(mapOf("freebuds-5" to 0x00, "freebuds-6" to 0x02, "freebuds-pro-3" to 0x00), variants)
    }

    @Test
    fun colourVariantIsOneUnsignedByte() {
        fun variant(vararg tlvs: Tlv) = DeviceInfoCommand.parse(Packet(CommandId(1, 7), tlvs.toList()))!!.subModelId
        assertEquals(0x17, variant(Tlv.of(25, 0x17)))
        assertEquals(0xFE, variant(Tlv.of(25, 0xFE)))
        assertNull(variant())
        assertNull(variant(Tlv.empty(25)))
        assertNull(variant(Tlv.of(25, 0, 2)))
    }

    @Test
    fun trimsNulPaddingAndTreatsEmptyAsNull() {
        val info = DeviceInfoCommand.parse(
            Packet(CommandId(1, 7), listOf(Tlv(3, "PLATFORM_B\u0000\u0000".toByteArray()), Tlv.empty(7))),
        )!!
        assertEquals("PLATFORM_B", info.platform)
        assertNull(info.firmware)
        assertNull(info.macAddress)
    }

    @Test
    fun ignoresOtherCommands() {
        assertNull(DeviceInfoCommand.parse(Packet(CommandId(1, 8), emptyList())))
    }
}
