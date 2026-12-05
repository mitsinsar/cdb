package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.tree.sampleNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ScrolledStepsCodecTest {
    private val node = sampleNode()

    private val results: Map<String, (Int) -> CommandResult> =
        mapOf(
            "tapped" to { steps -> CommandResult.Tapped(node, scrolledSteps = steps) },
            "doubleTapped" to { steps -> CommandResult.DoubleTapped(node, scrolledSteps = steps) },
            "rightClicked" to { steps -> CommandResult.RightClicked(node, scrolledSteps = steps) },
            "hovered" to { steps -> CommandResult.Hovered(node, scrolledSteps = steps) },
            "longPressed" to { steps -> CommandResult.LongPressed(node, scrolledSteps = steps) },
            "dragged" to { steps -> CommandResult.Dragged(node, node, scrolledSteps = steps) },
            "typed" to { steps -> CommandResult.Typed(node, 4, scrolledSteps = steps) },
            "pressed" to { steps -> CommandResult.Pressed(node, scrolledSteps = steps) },
            "pasted" to { steps -> CommandResult.Pasted(node, 4, scrolledSteps = steps) },
        )

    private fun encode(result: CommandResult): String =
        ResponseCodec.encode(Response(id = 3L, outcome = Response.Outcome.Success(result)))

    private fun decoded(result: CommandResult) =
        DecodeResult.Decoded(Response(id = 3L, outcome = Response.Outcome.Success(result)))

    @Test
    fun `round-trips the scrolled steps of every element result`() {
        results.forEach { (name, build) ->
            val result = build(6)

            assertEquals(decoded(result), ResponseCodec.decode(encode(result)), name)
            assertTrue(encode(result).contains("\"scrolledSteps\":6"), name)
        }
    }

    @Test
    fun `omits the scrolled steps when none were taken`() {
        results.forEach { (name, build) ->
            assertFalse(encode(build(0)).contains("scrolledSteps"), name)
        }
    }

    @Test
    fun `reads a result without scrolled steps as zero`() {
        results.forEach { (name, build) ->
            assertEquals(decoded(build(0)), ResponseCodec.decode(encode(build(0))), name)
        }
    }

    @Test
    fun `rejects negative scrolled steps`() {
        results.forEach { (name, build) ->
            val line = encode(build(0)).replace("{\"kind\"", "{\"scrolledSteps\":-1,\"kind\"")

            val rejected = ResponseCodec.decode(line)

            assertTrue(
                rejected is DecodeResult.Rejected && rejected.reason.contains("scrolledSteps"),
                "$name: $rejected",
            )
        }
    }
}
