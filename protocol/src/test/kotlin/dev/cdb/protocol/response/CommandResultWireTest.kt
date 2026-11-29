package dev.cdb.protocol.response

import dev.cdb.protocol.codec.wireName
import dev.cdb.protocol.tree.BARE_NODE_JSON
import dev.cdb.protocol.tree.WindowTree
import dev.cdb.protocol.tree.bareWireNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CommandResultWireTest {
    @Test
    fun `writes an info result with its contract names`() {
        val info = CommandResult.InfoResult(agentVersion = "0.1.0", windowCount = 2)

        assertEquals("""{"kind":"info","agentVersion":"0.1.0","windowCount":2}""", CommandResultCodec.encode(info))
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
}
