package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.tree.sampleNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GestureResultCodecTest {
    private fun success(result: CommandResult) = Response(id = 3L, outcome = Response.Outcome.Success(result))

    private fun failure(error: AgentError) = Response(id = 3L, outcome = Response.Outcome.Failure(error))

    private fun assertRoundTrips(response: Response) {
        assertEquals(DecodeResult.Decoded(response), ResponseCodec.decode(ResponseCodec.encode(response)))
    }

    private fun assertResultRoundTrips(result: CommandResult) = assertRoundTrips(success(result))

    @Test
    fun `round-trips a double tapped result`() {
        assertResultRoundTrips(CommandResult.DoubleTapped(sampleNode()))
        assertResultRoundTrips(CommandResult.DoubleTapped(null))
    }

    @Test
    fun `round-trips a right clicked result`() {
        assertResultRoundTrips(CommandResult.RightClicked(sampleNode()))
        assertResultRoundTrips(CommandResult.RightClicked(null))
    }

    @Test
    fun `round-trips a hovered result`() {
        assertResultRoundTrips(CommandResult.Hovered(sampleNode()))
        assertResultRoundTrips(CommandResult.Hovered(null))
    }

    @Test
    fun `round-trips a long pressed result`() {
        assertResultRoundTrips(CommandResult.LongPressed(sampleNode()))
        assertResultRoundTrips(CommandResult.LongPressed(null))
    }

    @Test
    fun `round-trips a scrolled result`() {
        assertResultRoundTrips(CommandResult.Scrolled(sampleNode(), steps = 3))
        assertResultRoundTrips(CommandResult.Scrolled(null, steps = 3))
    }

    @Test
    fun `round-trips a scrolled to result`() {
        assertResultRoundTrips(CommandResult.ScrolledTo(sampleNode(), steps = 7))
    }

    @Test
    fun `round-trips a dragged result`() {
        assertResultRoundTrips(CommandResult.Dragged(sampleNode(), sampleNode(name = "Other")))
        assertResultRoundTrips(CommandResult.Dragged(null, null))
    }

    @Test
    fun `decodes a not found error without reason or steps as before`() {
        val line = """{"id":3,"error":{"code":"not_found","message":"m","closest":["Save"]}}"""

        val decoded = ResponseCodec.decode(line)

        assertEquals(DecodeResult.Decoded(failure(AgentError.NotFound(listOf("Save")))), decoded)
    }

    @Test
    fun `round-trips a not found error with end of scroll and steps`() {
        val error = AgentError.NotFound(listOf("Save"), reason = NotFoundReason.END_OF_SCROLL, steps = 12)

        assertRoundTrips(failure(error))
    }

    @Test
    fun `writes the end of scroll reason and steps only when they are set`() {
        val plain = ResponseCodec.encode(failure(AgentError.NotFound(listOf("Save"))))
        val atEnd = AgentError.NotFound(emptyList(), reason = NotFoundReason.END_OF_SCROLL, steps = 4)
        val scrolled = ResponseCodec.encode(failure(atEnd))

        assertFalse(plain.contains("reason") || plain.contains("steps"))
        assertTrue(scrolled.contains(""""reason":"end_of_scroll","steps":4"""))
    }
}
