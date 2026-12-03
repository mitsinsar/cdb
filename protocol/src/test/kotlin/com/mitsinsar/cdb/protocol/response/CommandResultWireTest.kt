package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.tree.BARE_NODE_JSON
import com.mitsinsar.cdb.protocol.tree.WindowTree
import com.mitsinsar.cdb.protocol.tree.bareWireNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CommandResultWireTest {
    @Test
    fun `writes the info result with commands and ui state`() {
        val info = CommandResult.InfoResult(agentVersion = "0.1.0", windowCount = 2)

        val expected =
            """{"kind":"info","agentVersion":"0.1.0","windowCount":2,""" +
                """"commands":["info","dump","tap","screenshot"],"isUiStarted":true,"features":[]}"""
        assertEquals(expected, CommandResultCodec.encode(info))
    }

    @Test
    fun `reads an info result without commands as the first slice's four`() {
        val decoded = CommandResultCodec.decode("""{"kind":"info","agentVersion":"0.1.0","windowCount":2}""")

        val expected = CommandResult.InfoResult("0.1.0", 2, commands = SLICE_ONE_COMMANDS, isUiStarted = true)
        assertEquals(DecodeResult.Decoded(expected), decoded)
    }

    @Test
    fun `reads an info result whose ui has not started along with its commands`() {
        val text =
            """{"kind":"info","agentVersion":"0.2.0","windowCount":0,""" +
                """"commands":["info","wait"],"isUiStarted":false}"""

        val decoded = CommandResultCodec.decode(text)

        val expected = CommandResult.InfoResult("0.2.0", 0, commands = listOf("info", "wait"), isUiStarted = false)
        assertEquals(DecodeResult.Decoded(expected), decoded)
    }

    @Test
    fun `round-trips every wait outcome`() {
        val outcomes =
            mapOf(
                WaitOutcome.Found(bareWireNode) to """{"kind":"found","node":$BARE_NODE_JSON}""",
                WaitOutcome.Gone to """{"kind":"gone"}""",
                WaitOutcome.Changed(bareWireNode) to """{"kind":"changed","node":$BARE_NODE_JSON}""",
                WaitOutcome.Idle to """{"kind":"idle"}""",
            )

        outcomes.forEach { (outcome, outcomeJson) ->
            val line = CommandResultCodec.encode(CommandResult.Waited(outcome))
            assertEquals("""{"kind":"waited","outcome":$outcomeJson}""", line)
            assertEquals(DecodeResult.Decoded(CommandResult.Waited(outcome)), CommandResultCodec.decode(line))
        }
    }

    @Test
    fun `writes a tree result with its contract names`() {
        val window = WindowTree(index = 0, title = "Main", root = bareWireNode)
        val tree = CommandResult.TreeResult(listOf(window), hasTestTags = true, isComplete = false)

        val expected =
            """{"kind":"tree","windows":[{"index":0,"title":"Main","root":$BARE_NODE_JSON}],""" +
                """"hasTestTags":true,"isComplete":false}"""
        assertEquals(expected, CommandResultCodec.encode(tree))
    }

    @Test
    fun `writes a tapped result with its node`() {
        val tapped = CommandResult.Tapped(node = bareWireNode)

        assertEquals("""{"kind":"tapped","node":$BARE_NODE_JSON}""", CommandResultCodec.encode(tapped))
    }

    @Test
    fun `writes a tapped result without a node`() {
        assertEquals("""{"kind":"tapped"}""", CommandResultCodec.encode(CommandResult.Tapped(node = null)))
    }

    @Test
    fun `writes a screenshot result with its contract names`() {
        val screenshot =
            CommandResult.ScreenshotResult("aGVsbG8=", width = 800, height = 600, scale = 2.0, CaptureMethod.PAINT)

        val expected =
            """{"kind":"screenshot","pngBase64":"aGVsbG8=","width":800,"height":600,"scale":2,"method":"paint"}"""
        assertEquals(expected, CommandResultCodec.encode(screenshot))
    }

    @Test
    fun `names each capture method on the wire`() {
        val names = CaptureMethod.entries.map { method -> method.wireName() }

        assertEquals(listOf("skiko_snapshot", "paint", "screen_capture", "unknown"), names)
    }

    @Test
    fun `writes a successful response with its result`() {
        val response = Response(id = 3L, outcome = Response.Outcome.Success(CommandResult.Tapped(node = null)))

        assertEquals("""{"id":3,"result":{"kind":"tapped"}}""", ResponseCodec.encode(response))
    }

    @Test
    fun `round-trips the typed and pressed results`() {
        val results =
            mapOf(
                CommandResult.Typed(bareWireNode, characterCount = 5) to
                    """{"kind":"typed","node":$BARE_NODE_JSON,"characterCount":5}""",
                CommandResult.Typed(null, characterCount = 2) to """{"kind":"typed","characterCount":2}""",
                CommandResult.Pressed(bareWireNode) to """{"kind":"pressed","node":$BARE_NODE_JSON}""",
                CommandResult.Pressed(null) to """{"kind":"pressed"}""",
            )

        results.forEach { (result, json) ->
            assertEquals(json, CommandResultCodec.encode(result))
            assertEquals(DecodeResult.Decoded(result), CommandResultCodec.decode(json))
        }
    }
}
