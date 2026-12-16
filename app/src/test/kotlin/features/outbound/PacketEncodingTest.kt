package features.outbound

import features.outbound.share.encodeV2RayOutboundShareUrl
import features.outbound.usecase.importer.OutboundImportPipeline
import app.AppState
import app.OutboundGroupState
import app.OutboundState
import engine.singbox.config.compileOutbounds
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

class PacketEncodingTest {
    @Test
    fun vlessLinksDistinguishDefaultDisabledAndExplicitEncoding() = runBlocking {
        val base = "vless://00000000-0000-0000-0000-000000000000@example.invalid:443"
        for ((query, expected) in listOf(
            "" to null,
            "?packetEncoding=NoNe" to JsonPrimitive(""),
            "?packet_encoding=packetaddr" to JsonPrimitive("packetaddr"),
            "?packetEncoding=xudp" to JsonPrimitive("xudp"),
        )) {
            val outbound = parseOne(base + query)
            assertEquals(query, expected, outbound["packet_encoding"])
            val shared = requireNotNull(encodeV2RayOutboundShareUrl("vless", outbound, "test"))
            assertEquals(shared, expected, parseOne(shared)["packet_encoding"])
        }
    }

    @Test
    fun mihomoNoneIsOmittedForVlessAndVmess() = runBlocking {
        for (type in listOf("vless", "vmess")) {
            val outbound = parseOne(
                "proxies:\n  - {name: test, type: $type, server: example.invalid, port: 443, " +
                    "uuid: 00000000-0000-0000-0000-000000000000, packet-encoding: none}",
            )
            assertEquals(type, null, outbound["packet_encoding"])
        }
    }

    @Test
    fun managedConfigDropsLegacyNoneWithoutDroppingExplicitEmpty() {
        val outbounds = listOf(" NoNe ", "", "xudp").mapIndexed { idx, encoding ->
            OutboundState(idx + 1, 1, "node-$idx", "vless", """{"packet_encoding":"$encoding"}""")
        }
        val state = AppState(outboundGroups = listOf(OutboundGroupState(1, "test")), outbounds = outbounds)
        val compiled = compileOutbounds(JsonObject(emptyMap()), state).map { it.jsonObject }
        for ((outbound, expected) in outbounds.zip(listOf(null, JsonPrimitive(""), JsonPrimitive("xudp")))) {
            val result = compiled.single { it["tag"] == JsonPrimitive(outbound.tag) }
            assertEquals(outbound.remarks, expected, result["packet_encoding"])
        }
    }

    private suspend fun parseOne(input: String): JsonObject =
        Json.parseToJsonElement(OutboundImportPipeline.parse(input).outbounds.single().json).jsonObject
}