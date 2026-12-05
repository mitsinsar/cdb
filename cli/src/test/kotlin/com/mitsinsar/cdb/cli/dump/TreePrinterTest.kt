package com.mitsinsar.cdb.cli.dump

import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.LayerKind
import com.mitsinsar.cdb.protocol.tree.NodeLayer
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TreePrinterTest {
    @Test
    fun `indents children by two spaces`() {
        val tree = sampleTree(sampleNode(name = "Root", children = listOf(sampleNode(name = "Child"))))

        val text = printTree(tree)

        val expected =
            "window 0 \"Main\"\n" +
                "  push button \"Root\" 10,20 100.5x40 enabled showing\n" +
                "    push button \"Child\" 10,20 100.5x40 enabled showing"
        assertEquals(expected, text)
    }

    @Test
    fun `escapes newlines in names so a node stays on one line`() {
        val tree = sampleTree(sampleNode(name = "Line one\nLine two"))

        val text = printTree(tree)

        assertEquals("  push button \"Line one\\nLine two\" 10,20 100.5x40 enabled showing", text.lines()[1])
    }

    @Test
    fun `escapes quotes tabs and backslashes so a name reads back unambiguously`() {
        val tree = sampleTree(sampleNode(name = "Say \"hi\"\tC:\\temp"))

        val text = printTree(tree)

        val expected = "  push button \"Say \\\"hi\\\"\\tC:\\\\temp\" 10,20 100.5x40 enabled showing"
        assertEquals(expected, text.lines()[1])
    }

    @Test
    fun `shows in menu bar in a dump`() {
        val item = sampleNode(name = "View").copy(states = setOf(NodeState.ENABLED, NodeState.IN_MENU_BAR))

        val text = printTree(sampleTree(item))

        assertEquals("  push button \"View\" 10,20 100.5x40 enabled in menu bar", text.lines()[1])
    }

    @Test
    fun `shows unchecked in a dump`() {
        val box = sampleNode().copy(states = setOf(NodeState.ENABLED, NodeState.UNCHECKED))

        val text = printTree(sampleTree(box))

        assertEquals("  push button \"Settings\" 10,20 100.5x40 enabled unchecked", text.lines()[1])
    }

    @Test
    fun `shows mixed in a dump`() {
        val box = sampleNode().copy(states = setOf(NodeState.ENABLED, NodeState.MIXED))

        val text = printTree(sampleTree(box))

        assertEquals("  push button \"Settings\" 10,20 100.5x40 enabled mixed", text.lines()[1])
    }

    @Test
    fun `omits empty parts`() {
        val bare = sampleNode(name = null).copy(role = "", states = emptySet(), bounds = Bounds(0.0, 0.0, 5.0, 6.0))

        val text = printTree(sampleTree(bare))

        assertEquals("  0,0 5x6", text.lines()[1])
    }

    @Test
    fun `shows the test tag and the value when present`() {
        val field = sampleNode(name = "Search").copy(role = "text", value = "cats", testTag = "search")

        val text = printTree(sampleTree(field))

        assertEquals("  text \"Search\" value=\"cats\" [tag=search] 10,20 100.5x40 enabled showing", text.lines()[1])
    }

    @Test
    fun `writes the popup layer after the tag`() {
        val item = sampleNode(name = "Rename").copy(testTag = "rename", layer = NodeLayer(1, LayerKind.POPUP))

        val text = printTree(sampleTree(item))

        val expected = "  push button \"Rename\" [tag=rename] [popup layer 1] 10,20 100.5x40 enabled showing"
        assertEquals(expected, text.lines()[1])
    }

    @Test
    fun `writes the dialog layer of an element`() {
        val button = sampleNode(name = "Remove").copy(layer = NodeLayer(2, LayerKind.DIALOG))

        val text = printTree(sampleTree(button))

        assertEquals("  push button \"Remove\" [dialog layer 2] 10,20 100.5x40 enabled showing", text.lines()[1])
    }

    @Test
    fun `writes a layer of unknown kind without a kind word`() {
        val button = sampleNode(name = "Copy").copy(layer = NodeLayer(3, LayerKind.UNKNOWN))

        val text = printTree(sampleTree(button))

        assertEquals("  push button \"Copy\" [layer 3] 10,20 100.5x40 enabled showing", text.lines()[1])
    }

    @Test
    fun `writes no layer for an element outside any`() {
        val text = printTree(sampleTree(sampleNode(name = "Increment")))

        assertEquals("  push button \"Increment\" 10,20 100.5x40 enabled showing", text.lines()[1])
    }

    @Test
    fun `shows the description when it differs from the name`() {
        val button = sampleNode(name = "Settings").copy(description = "Opens the settings")

        val text = printTree(sampleTree(button))

        val expected = "  push button \"Settings\" desc=\"Opens the settings\" 10,20 100.5x40 enabled showing"
        assertEquals(expected, text.lines()[1])
    }

    @Test
    fun `omits the description when it repeats the name`() {
        val button = sampleNode(name = "Settings").copy(description = "Settings")

        val text = printTree(sampleTree(button))

        assertEquals("  push button \"Settings\" 10,20 100.5x40 enabled showing", text.lines()[1])
    }

    @Test
    fun `prints each window with its own header`() {
        val windows = listOf(WindowTree(0, "Main", sampleNode()), WindowTree(1, "Prefs", sampleNode()))

        val text = printTree(CommandResult.TreeResult(windows, hasTestTags = true))

        val headers = text.lines().filter { line -> !line.startsWith(" ") }
        assertEquals(listOf("window 0 \"Main\"", "window 1 \"Prefs\""), headers)
    }

    @Test
    fun `prints nothing when no window is showing`() {
        val text = printTree(CommandResult.TreeResult(emptyList(), hasTestTags = true))

        assertEquals("", text)
    }
}
