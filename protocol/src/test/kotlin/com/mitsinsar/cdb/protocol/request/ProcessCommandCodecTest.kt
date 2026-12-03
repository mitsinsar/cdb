package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private fun encoded(command: Command): String = command.toJsonObject().toJsonText()

class ProcessCommandCodecTest {
    @Test
    fun `writes the process command without threads`() {
        val json = encoded(Command.ProcessInfo())

        assertEquals("""{"command":"process"}""", json)
    }

    @Test
    fun `writes withThreads only when asked`() {
        val withThreads = encoded(Command.ProcessInfo(withThreads = true))
        val withoutThreads = encoded(Command.ProcessInfo(withThreads = false))

        assertTrue(withThreads.contains(""""withThreads":true"""), withThreads)
        assertFalse(withoutThreads.contains("withThreads"), withoutThreads)
    }

    @Test
    fun `reads the process command back`() {
        val request = Request(7L, "secret", ProtocolVersion.CURRENT, Command.ProcessInfo(withThreads = true))

        val decoded = RequestCodec.decode(RequestCodec.encode(request))

        assertEquals(DecodeResult.Decoded(request), decoded)
    }
}
