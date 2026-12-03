package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.tree.sampleNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class ClipboardResultCodecTest {
    private fun assertRoundTrips(result: CommandResult) {
        val response = Response(id = 3L, outcome = Response.Outcome.Success(result))

        assertEquals(DecodeResult.Decoded(response), ResponseCodec.decode(ResponseCodec.encode(response)))
    }

    @Test
    fun `round-trips a clipboard text result with and without text`() {
        assertRoundTrips(CommandResult.ClipboardText("https://example.com/cdb"))
        assertRoundTrips(CommandResult.ClipboardText(null))
    }

    @Test
    fun `round-trips a clipboard written result`() {
        assertRoundTrips(CommandResult.ClipboardWritten)
    }

    @Test
    fun `round-trips a pasted result with and without a node`() {
        assertRoundTrips(CommandResult.Pasted(sampleNode(), characterCount = 5))
        assertRoundTrips(CommandResult.Pasted(null, characterCount = 0))
    }

    @Test
    fun `names the clipboard results on the wire`() {
        assertEquals(
            """{"kind":"clipboard","text":"abc"}""",
            CommandResultCodec.encode(CommandResult.ClipboardText("abc")),
        )
        assertEquals("""{"kind":"clipboardSet"}""", CommandResultCodec.encode(CommandResult.ClipboardWritten))
    }

    @Test
    fun `never encodes the pasted text in the pasted result`() {
        val encoded = CommandResultCodec.encode(CommandResult.Pasted(null, characterCount = 11))

        assertEquals("""{"kind":"pasted","characterCount":11}""", encoded)
        assertFalse(encoded.contains("text"))
    }
}
