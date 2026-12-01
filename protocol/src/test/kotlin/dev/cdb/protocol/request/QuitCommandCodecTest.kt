package dev.cdb.protocol.request

import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.ProtocolVersion
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class QuitCommandCodecTest {
    @Test
    fun `round trips a quit request`() {
        val request = Request(7L, "secret", ProtocolVersion.CURRENT, Command.Quit)

        val decoded = RequestCodec.decode(RequestCodec.encode(request))

        assertEquals(DecodeResult.Decoded(request), decoded)
        assertEquals("quit", Command.Quit.wireName)
    }
}
