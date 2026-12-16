package features.outbound

import features.outbound.editor.OutboundEditorDocument
import features.outbound.editor.OutboundEditorRegistry
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HttpOutboundEditorTest {
    @Test
    fun automaticVersionUsesHttp2UnlessPathOrHostRequiresHttp11() {
        val automatic = http()
        val automaticZero = automatic.setText("version", "0")
        assertTrue(automatic.isFieldVisible("idle_timeout"))
        assertTrue(automaticZero.isFieldVisible("idle_timeout"))
        assertFalse(automaticZero.setText("path", "/proxy").isFieldVisible("idle_timeout"))

        val hostHeader = automatic.withHeaders("""{"hOsT":["proxy.example"]}""")
        assertFalse(hostHeader.isFieldVisible("idle_timeout"))
        assertTrue(automatic.withHeaders("""{"Host":["","proxy.example"]}""").isFieldVisible("idle_timeout"))
        assertFalse(automatic.setEntries("headers", listOf("Host" to "proxy.example")).isFieldVisible("idle_timeout"))
    }

    @Test
    fun saveOmitsOnlyInactiveOptionsAndRetainsThemInDraft() {
        val http3 = http()
            .setText("version", "3")
            .setBoolean("tls.enabled", true)
            .setText("idle_timeout", "30s")
            .setText("initial_packet_size", "1252")
            .setBoolean("disable_path_mtu_discovery", true)
        val http2 = http3.setText("version", "2")
        val http11 = http2.setText("version", "1").setText("max_concurrent_streams", "invalid")

        assertEquals(http3.value, http3.exported())
        val quicOnly = setOf("initial_packet_size", "disable_path_mtu_discovery")
        assertEquals(JsonObject(http2.value - quicOnly), http2.exported())
        assertEquals(
            JsonObject(http11.value - (quicOnly + setOf("idle_timeout", "max_concurrent_streams"))),
            http11.exported(),
        )
        assertEquals("1252", http11.text("initial_packet_size"))
    }

    @Test
    fun versionValidationIdentifiesPathHostAndTlsConflicts() {
        val withPath = http().setText("path", "/proxy")
        val withPathAndHost = withPath.withHeaders("""{"Host":"proxy.example"}""")
        assertEquals(listOf("path"), withPathAndHost.validate().map { it.path })
        assertEquals(listOf("version"), withPath.setText("version", "2").validate().map { it.path })
        assertEquals(listOf("tls.enabled"), http().setText("version", "3").validate().map { it.path })
        assertEquals(listOf("tls.enabled"), http().setBoolean("disable_version_fallback", true).validate().map { it.path })
        assertTrue(http().validate().isEmpty())
    }

    @Test
    fun savePreservesVlessXhttpTransport() {
        val document = OutboundEditorDocument(
            Json.parseToJsonElement(
                """{
                    "type":"vless", "tag":"test", "server":"proxy.example", "server_port":443,
                    "uuid":"00000000-0000-0000-0000-000000000000",
                    "transport":{"type":"xhttp","host":"proxy.example","path":"/proxy","mode":"stream-up",
                        "uplink_http_method":"POST","headers":{"Host":"proxy.example"}}
                }""",
            ).jsonObject,
        )
        assertEquals(document.value, document.exported())
    }

    private fun http() = OutboundEditorDocument.create("http", "test")
        .setText("server", "proxy.example")
        .setText("server_port", "443")

    private fun OutboundEditorDocument.withHeaders(headers: String) =
        copy(value = JsonObject(value + ("headers" to Json.parseToJsonElement(headers))))

    private fun OutboundEditorDocument.isFieldVisible(path: String): Boolean =
        OutboundEditorRegistry.schema(type).fields.any { it.path == path && isVisible(it) }

    private fun OutboundEditorDocument.exported() = Json.parseToJsonElement(toImported("Test").json).jsonObject
}
