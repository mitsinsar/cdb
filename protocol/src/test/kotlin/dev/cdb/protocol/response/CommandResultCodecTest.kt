package dev.cdb.protocol.response

import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.json.toJsonText
import dev.cdb.protocol.tree.WindowTree
import dev.cdb.protocol.tree.sampleNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CommandResultCodecTest {
    private val plainScreenshot =
        CommandResult.ScreenshotResult("aGVsbG8=", width = 800, height = 600, scale = 2.0, CaptureMethod.PAINT)

    @Test
    fun `round trips a screenshot with its tree`() {
        val screenshot = plainScreenshot.copy(tree = WindowTree(0, "Main", sampleNode()))

        val decoded = CommandResultCodec.decode(CommandResultCodec.encode(screenshot))

        assertEquals(DecodeResult.Decoded(screenshot), decoded)
    }

    @Test
    fun `leaves out the tree and completeness when not set`() {
        val line = CommandResultCodec.encode(plainScreenshot)

        assertFalse("tree" in line)
        assertFalse("isTreeComplete" in line)
    }

    @Test
    fun `round trips a partial tree`() {
        val screenshot = plainScreenshot.copy(tree = WindowTree(0, "Main", sampleNode()), isTreeComplete = false)

        val line = CommandResultCodec.encode(screenshot)

        assertTrue(""""isTreeComplete":false""" in line)
        assertEquals(DecodeResult.Decoded(screenshot), CommandResultCodec.decode(line))
    }

    @Test
    fun `round-trips a tree result on its own`() {
        val tree = CommandResult.TreeResult(listOf(WindowTree(0, "Main", sampleNode())), hasTestTags = false)

        val decoded = CommandResultCodec.decode(CommandResultCodec.encode(tree))

        assertEquals(DecodeResult.Decoded(tree), decoded)
    }

    @Test
    fun `round-trips a tree result that is incomplete`() {
        val tree = CommandResult.TreeResult(listOf(WindowTree(0, "Main", sampleNode())), false, isComplete = false)

        val decoded = CommandResultCodec.decode(CommandResultCodec.encode(tree))

        assertEquals(DecodeResult.Decoded(tree), decoded)
    }

    @Test
    fun `decodes a tree result without isComplete as complete`() {
        val decoded = CommandResultCodec.decode("""{"kind":"tree","windows":[],"hasTestTags":true}""")

        val expected = CommandResult.TreeResult(emptyList(), hasTestTags = true, isComplete = true)
        assertEquals(DecodeResult.Decoded(expected), decoded)
    }

    @Test
    fun `encodes a result in the same shape a response carries it`() {
        val info = CommandResult.InfoResult(agentVersion = "0.1.0", windowCount = 2)

        val responseLine = ResponseCodec.encode(Response(id = 1L, outcome = Response.Outcome.Success(info)))

        assertEquals("""{"id":1,"result":${CommandResultCodec.encode(info)}}""", responseLine)
    }

    @Test
    fun `encodes a result as an object with the same fields as its text`() {
        val waited = CommandResult.Waited(WaitOutcome.Idle)

        val encoded = CommandResultCodec.encodeObject(waited)

        assertEquals(CommandResultCodec.encode(waited), encoded.toJsonText())
    }

    @Test
    fun `rejects text that is not a result`() {
        val decoded = CommandResultCodec.decode("""{"kind":"tree"}""")

        assertTrue(decoded is DecodeResult.Rejected)
    }

    @Test
    fun `reads info without features as an empty list`() {
        val decoded = CommandResultCodec.decode("""{"kind":"info","agentVersion":"0.1.0","windowCount":1}""")

        val expected = CommandResult.InfoResult(agentVersion = "0.1.0", windowCount = 1, features = emptyList())
        assertEquals(DecodeResult.Decoded(expected), decoded)
    }

    @Test
    fun `round-trips the features of an info result`() {
        val info = CommandResult.InfoResult("0.1.0", 1, features = listOf("selectorRole", "elementChecks"))

        assertEquals(DecodeResult.Decoded(info), CommandResultCodec.decode(CommandResultCodec.encode(info)))
    }
}
