package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ScrollToCodecTest {
    private val save = TapTarget.ByText("Save", TextMatch.EXACT, index = null)

    private fun request(command: Command) =
        Request(id = 7L, token = "secret", protocolVersion = ProtocolVersion.CURRENT, command = command)

    private fun encode(command: Command): String = RequestCodec.encode(request(command))

    private fun withMaxSteps(maxSteps: Int): String =
        encode(Command.ScrollTo(save, null, maxSteps = 7)).replace("\"maxSteps\":7", "\"maxSteps\":$maxSteps")

    @Test
    fun `round-trips a scroll to command`() {
        val command = Command.ScrollTo(save, WindowSelector.ByTitle("Main"), maxSteps = 12, targetWaitMs = 500L)

        assertEquals(DecodeResult.Decoded(request(command)), RequestCodec.decode(encode(command)))
    }

    @Test
    fun `names the command scrollTo on the wire`() {
        assertTrue(encode(Command.ScrollTo(save, null)).contains("\"command\":\"scrollTo\""))
    }

    @Test
    fun `defaults to 50 steps and the default target wait`() {
        val command = Command.ScrollTo(save, null)

        assertEquals(SCROLL_TO_DEFAULT_MAX_STEPS, command.maxSteps)
        assertEquals(DEFAULT_TARGET_WAIT_MS, command.targetWaitMs)
    }

    @Test
    fun `reads the default steps when the field is absent`() {
        val line = encode(Command.ScrollTo(save, null, maxSteps = 7)).replace(",\"maxSteps\":7", "")

        assertFalse(line.contains("maxSteps"))
        assertEquals(DecodeResult.Decoded(request(Command.ScrollTo(save, null))), RequestCodec.decode(line))
    }

    @Test
    fun `accepts the smallest and the largest step counts`() {
        listOf(1, SCROLL_TO_MAX_STEPS).forEach { maxSteps ->
            val command = Command.ScrollTo(save, null, maxSteps = maxSteps)

            assertEquals(DecodeResult.Decoded(request(command)), RequestCodec.decode(encode(command)))
        }
    }

    @Test
    fun `rejects step counts outside 1 to 500`() {
        listOf(0, -1, SCROLL_TO_MAX_STEPS + 1).forEach { maxSteps ->
            val rejected = RequestCodec.decode(withMaxSteps(maxSteps))

            assertTrue((rejected as DecodeResult.Rejected).reason.contains("maxSteps"), "$maxSteps")
        }
    }
}
