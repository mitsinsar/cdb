package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val ENVELOPE = """{"id":7,"token":"secret","protocolVersion":1,"""

class MenuCommandCodecTest {
    private fun request(command: Command) =
        Request(id = 7L, token = "secret", protocolVersion = ProtocolVersion.CURRENT, command = command)

    private fun assertRoundTrips(command: Command) {
        assertEquals(DecodeResult.Decoded(request(command)), RequestCodec.decode(RequestCodec.encode(request(command))))
    }

    @Test
    fun `round trips a menu list request`() {
        assertRoundTrips(Command.ListMenu(WindowSelector.ByTitle("Main")))
        assertRoundTrips(Command.ListMenu(window = null))
        assertEquals("""$ENVELOPE"command":"menu"}""", RequestCodec.encode(request(Command.ListMenu(null))))
    }

    @Test
    fun `round trips a menu invoke request`() {
        assertRoundTrips(Command.InvokeMenu(WindowSelector.ByIndex(1), listOf("View", "Work")))
        assertRoundTrips(Command.InvokeMenu(window = null, path = listOf("View", "Work")))
        val expected = """$ENVELOPE"command":"menuInvoke","path":["View","Work"]}"""
        assertEquals(expected, RequestCodec.encode(request(Command.InvokeMenu(null, listOf("View", "Work")))))
    }

    @Test
    fun `rejects a menu invoke with no path`() {
        val result = RequestCodec.decode("""$ENVELOPE"command":"menuInvoke","path":[]}""")

        val reason = (result as DecodeResult.Rejected).reason
        assertTrue("path" in reason, reason)
    }
}
