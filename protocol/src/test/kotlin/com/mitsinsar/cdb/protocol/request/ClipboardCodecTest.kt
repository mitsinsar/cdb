package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ClipboardCodecTest {
    private val window = WindowSelector.ByTitle("Main")

    private fun request(command: Command) =
        Request(id = 7L, token = "secret", protocolVersion = ProtocolVersion.CURRENT, command = command)

    private fun assertRoundTrips(command: Command) {
        val decoded = RequestCodec.decode(RequestCodec.encode(request(command)))

        assertEquals(DecodeResult.Decoded(request(command)), decoded)
    }

    @Test
    fun `round-trips clipboard get`() {
        assertRoundTrips(Command.ClipboardGet)
    }

    @Test
    fun `round-trips clipboard set`() {
        assertRoundTrips(Command.ClipboardSet("cdb-check"))
    }

    @Test
    fun `round-trips paste with and without a target`() {
        val target = TapTarget.ByText("Search", TextMatch.EXACT, index = null)

        assertRoundTrips(Command.Paste("hello", target, window, restore = true))
        assertRoundTrips(Command.Paste("hello", target = null, window = null, restore = false))
    }

    @Test
    fun `names the clipboard commands on the wire`() {
        assertEquals("clipboardGet", Command.ClipboardGet.wireName)
        assertEquals("clipboardSet", Command.ClipboardSet("text").wireName)
        assertEquals("paste", Command.Paste("text", null, null, restore = true).wireName)
    }

    @Test
    fun `rejects clipboard set without text`() {
        val line = """{"id":7,"token":"secret","protocolVersion":1,"command":"clipboardSet"}"""

        val decoded = RequestCodec.decode(line)

        assertTrue(decoded is DecodeResult.Rejected, "Decoded: $decoded")
    }
}
