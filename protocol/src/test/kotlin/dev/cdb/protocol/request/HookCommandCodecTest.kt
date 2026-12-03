package dev.cdb.protocol.request

import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.ProtocolVersion
import dev.cdb.protocol.json.toJsonText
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
}
