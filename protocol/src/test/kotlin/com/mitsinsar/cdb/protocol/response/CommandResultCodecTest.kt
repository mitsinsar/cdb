package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.tree.LayerKind
import com.mitsinsar.cdb.protocol.tree.NodeLayer
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import com.mitsinsar.cdb.protocol.tree.sampleNode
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

    @Test
    fun `reads back a tree whose elements carry layers`() {
        val menuItem = sampleNode(name = "Rename").copy(layer = NodeLayer(1, LayerKind.POPUP))
        val window = WindowTree(0, "Main", sampleNode(children = listOf(menuItem)))
        val tree = CommandResult.TreeResult(listOf(window), hasTestTags = false)

        val decoded = CommandResultCodec.decode(CommandResultCodec.encode(tree))

        assertEquals(DecodeResult.Decoded(tree), decoded)
    }

    @Test
    fun `reads an element without a layer as outside any`() {
        val decoded = CommandResultCodec.decode(treeLineWithLayer(layerJson = null))

        assertEquals(null, decodedRoot(decoded).layer)
    }

    @Test
    fun `reads an unknown layer kind as unknown`() {
        val decoded = CommandResultCodec.decode(treeLineWithLayer("""{"index":2,"kind":"sheet"}"""))

        assertEquals(NodeLayer(2, LayerKind.UNKNOWN), decodedRoot(decoded).layer)
    }

    @Test
    fun `rejects a layer index below one`() {
        val decoded = CommandResultCodec.decode(treeLineWithLayer("""{"index":0,"kind":"popup"}"""))

        assertTrue(decoded is DecodeResult.Rejected)
    }

    private fun treeLineWithLayer(layerJson: String?): String {
        val layerField = layerJson?.let { json -> ""","layer":$json""" }.orEmpty()
        val node =
            """{"role":"label","states":[],"bounds":{"x":0,"y":0,"width":0,"height":0},"windowIndex":0""" +
                """$layerField,"children":[]}"""
        return """{"kind":"tree","windows":[{"index":0,"title":"Main","root":$node}],"hasTestTags":false}"""
    }

    private fun decodedRoot(decoded: DecodeResult<CommandResult>): UiNode {
        val tree = (decoded as DecodeResult.Decoded).value as CommandResult.TreeResult
        return tree.windows.single().root
    }

    @Test
    fun `round-trips the menu items a key press invoked`() {
        val pressed = CommandResult.Pressed(null, menuItems = listOf(listOf("View", "Work"), listOf("File", "New")))

        val line = CommandResultCodec.encode(pressed)

        assertTrue(""""menuItems":[["View","Work"],["File","New"]]""" in line, line)
        assertEquals(DecodeResult.Decoded(pressed), CommandResultCodec.decode(line))
    }

    @Test
    fun `reads a key result without menu items as none`() {
        val decoded = CommandResultCodec.decode("""{"kind":"pressed"}""")

        assertEquals(DecodeResult.Decoded(CommandResult.Pressed(null)), decoded)
        assertFalse("menuItems" in CommandResultCodec.encode(CommandResult.Pressed(null)))
    }
}
