package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.DecodeResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class QuitResultCodecTest {
    @Test
    fun `round trips a quit answer`() {
        val result = CommandResult.QuitRequested(closedWindows = 1)

        val encoded = CommandResultCodec.encode(result)

        assertEquals("""{"kind":"quitRequested","closedWindows":1}""", encoded)
        assertEquals(DecodeResult.Decoded(result), CommandResultCodec.decode(encoded))
    }

    @Test
    fun `rejects a quit answer without a window count`() {
        val decoded = CommandResultCodec.decode("""{"kind":"quitRequested"}""")

        assertTrue(decoded is DecodeResult.Rejected, "Decoded: $decoded")
    }
}
