package com.mitsinsar.cdb.cli.dump

import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.LayerKind
import com.mitsinsar.cdb.protocol.tree.NodeLayer
import com.mitsinsar.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CompactTreePrinterTest {
    private val all = CompactOptions()

    @Test
    fun `skips unnamed containers`() {
        val tree = sampleTree(sampleNode(name = "Root", children = listOf(sampleNode(name = null), sampleNode("Save"))))

        val lines = printCompactTree(tree, all).lines()

        assertEquals(
            listOf("window 0 \"Main\"", "  push button \"Root\" 10,20 100.5x40 enabled showing"),
            lines.take(2),
        )
        assertEquals(3, lines.size)
        assertEquals("    push button \"Save\" 10,20 100.5x40 enabled showing", lines[2])
    }

    @Test
    fun `keeps the layer on a compact line`() {
        val item = sampleNode("Rename").copy(layer = NodeLayer(1, LayerKind.POPUP))

        val lines = printCompactTree(sampleTree(item), all).lines()

        assertEquals("  push button \"Rename\" [popup layer 1] 10,20 100.5x40 enabled showing", lines[1])
    }

    @Test
    fun `folds a single child chain`() {
        val chain = sampleNode(null, listOf(sampleNode(null, listOf(sampleNode("Save")))))

        val lines = printCompactTree(sampleTree(chain), all).lines()

        assertEquals(listOf("window 0 \"Main\"", "  push button \"Save\" 10,20 100.5x40 enabled showing"), lines)
    }

    @Test
    fun `keeps ancestors of a filtered match`() {
        val branch = sampleNode("Panel", listOf(sampleNode("Save"), sampleNode("Cancel")))
        val tree = sampleTree(sampleNode("Root", listOf(branch, sampleNode("Other"))))

        val text = printCompactTree(tree, CompactOptions(filter = "sAVe"))

        val names = text.lines().drop(1).map { line -> line.trim().substringAfter("\"").substringBefore("\"") }
        assertEquals(listOf("Root", "Panel", "Save"), names)
    }

    @Test
    fun `matches the filter on the test tag and the value`() {
        val tagged = sampleNode("A").copy(testTag = "search-box")
        val valued = sampleNode("B").copy(value = "Search me")
        val tree = sampleTree(sampleNode("Root", listOf(tagged, valued, sampleNode("C"))))

        val text = printCompactTree(tree, CompactOptions(filter = "search"))

        assertEquals(listOf("Root", "A", "B"), text.lines().drop(1).map { line -> line.trim().split("\"")[1] })
    }

    @Test
    fun `cuts deeper nodes with a count`() {
        val deep = sampleNode("Deep", listOf(sampleNode("Deeper")))
        val tree = sampleTree(sampleNode("Root", listOf(sampleNode("Mid", listOf(deep, sampleNode("Side"))))))

        val lines = printCompactTree(tree, CompactOptions(maxDepth = 2)).lines()

        assertEquals(4, lines.size)
        assertEquals("      … 3 more", lines.last())
    }

    @Test
    fun `escapes quotes and newlines`() {
        val tree = sampleTree(sampleNode("Say \"hi\"\nnow"))

        val lines = printCompactTree(tree, all).lines()

        assertEquals("  push button \"Say \\\"hi\\\"\\nnow\" 10,20 100.5x40 enabled showing", lines[1])
    }

    @Test
    fun `prints one header per window and drops windows without a match`() {
        val windows = listOf(WindowTree(0, "Main", sampleNode("Save")), WindowTree(1, "Prefs", sampleNode("Theme")))

        val text =
            printCompactTree(CommandResult.TreeResult(windows, hasTestTags = true), CompactOptions(filter = "theme"))

        assertEquals(listOf("window 1 \"Prefs\""), text.lines().filter { line -> line.startsWith("window") })
    }

    @Test
    fun `filters the protocol tree and keeps the completeness flags`() {
        val tree = sampleTree(sampleNode("Root", listOf(sampleNode("Save"), sampleNode("Cancel"))), hasTestTags = false)

        val filtered = filterTree(tree.copy(isComplete = false), "save")

        assertEquals(
            listOf("Save"),
            filtered.windows
                .single()
                .root.children
                .map { node -> node.name },
        )
        assertEquals(false to false, filtered.hasTestTags to filtered.isComplete)
    }
}
