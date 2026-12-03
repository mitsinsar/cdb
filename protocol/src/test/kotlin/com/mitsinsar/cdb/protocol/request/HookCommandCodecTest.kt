package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HookCommandCodecTest {
    private fun request(command: Command) =
        Request(id = 7L, token = "secret", protocolVersion = ProtocolVersion.CURRENT, command = command)

    private fun assertRoundTrips(command: Command) {
        val decoded = RequestCodec.decode(RequestCodec.encode(request(command)))

        assertEquals(DecodeResult.Decoded(request(command)), decoded)
    }

    private fun decodeCommand(fields: String): DecodeResult<Request> =
        RequestCodec.decode("""{"id":7,"token":"secret","protocolVersion":1,$fields}""")

    @Test
    fun `encodes a state request for every state without a name`() {
        val json = Command.ReadState(StateSelection.All).toJsonObject().toJsonText()

        assertEquals("""{"command":"state"}""", json)
    }

    @Test
    fun `round-trips a named state request`() {
        assertRoundTrips(Command.ReadState(StateSelection.Named("counter")))
    }

    @Test
    fun `refuses an empty state name`() {
        val decoded = decodeCommand(""""command":"state","name":""""")

        assertTrue(decoded is DecodeResult.Rejected, "Decoded: $decoded")
    }

    @Test
    fun `round-trips a route with parameters in order`() {
        val parameters = linkedMapOf("tab" to "privacy", "section" to "cookies", "anchor" to "top")
        val command = Command.Open(OpenTarget.Route("settings", parameters))

        val decoded = RequestCodec.decode(RequestCodec.encode(request(command)))

        assertEquals(DecodeResult.Decoded(request(command)), decoded)
        val decodedTarget = ((decoded as DecodeResult.Decoded).value.command as Command.Open).target
        assertEquals(listOf("tab", "section", "anchor"), (decodedTarget as OpenTarget.Route).parameters.keys.toList())
    }

    @Test
    fun `round-trips a link`() {
        assertRoundTrips(Command.Open(OpenTarget.Link("cdbsample://dialog")))
    }

    @Test
    fun `refuses open with both a route and a link`() {
        val decoded = decodeCommand(""""command":"open","route":"dialog","link":"cdbsample://dialog"""")

        assertTrue(decoded is DecodeResult.Rejected, "Decoded: $decoded")
    }

    @Test
    fun `refuses open with neither`() {
        val decoded = decodeCommand(""""command":"open"""")

        assertTrue(decoded is DecodeResult.Rejected, "Decoded: $decoded")
    }

    @Test
    fun `refuses parameters with a link`() {
        val decoded = decodeCommand(""""command":"open","link":"cdbsample://dialog","parameters":{"tab":"a"}""")

        assertTrue(decoded is DecodeResult.Rejected, "Decoded: $decoded")
    }

    @Test
    fun `refuses a parameter that is not a string`() {
        val decoded = decodeCommand(""""command":"open","route":"settings","parameters":{"tab":3}""")

        assertTrue(decoded is DecodeResult.Rejected, "Decoded: $decoded")
    }

    @Test
    fun `round-trips the route list request`() {
        assertRoundTrips(Command.ListRoutes)
    }
}
