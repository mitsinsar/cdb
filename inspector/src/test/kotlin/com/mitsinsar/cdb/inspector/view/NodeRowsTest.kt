package com.mitsinsar.cdb.inspector.view

import com.mitsinsar.cdb.inspector.NodeWording
import com.mitsinsar.cdb.inspector.sampleNode
import com.mitsinsar.cdb.inspector.sampleWindow
import com.mitsinsar.cdb.inspector.sampleWording
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NodeRowsTest {
    private val context = RowContext(ImageSize(width = 900, height = 400, scale = 1.0), sampleWording, emptyMap())

    private val tree =
        sampleWindow(
            sampleNode("panel", name = "A", children = listOf(sampleNode("label", name = "B"))),
            sampleNode("label", name = "C"),
        )

    @Test
    fun `numbers rows in pre-order`() {
        val rows = nodeRowsOf(tree, context)

        val expected = listOf(0 to "frame Sample", 1 to "panel A", 2 to "label B", 3 to "label C")
        assertEquals(expected, rows.map { row -> row.id to row.line })
    }

    @Test
    fun `writes child paths from the root`() {
        val rows = nodeRowsOf(tree, context)

        assertEquals(listOf("", "0", "0.0", "1"), rows.map { row -> row.path })
    }

    @Test
    fun `indents by depth`() {
        val rows = nodeRowsOf(tree, context)

        assertEquals(listOf(0, 1, 2, 1), rows.map { row -> row.depth })
    }

    @Test
    fun `writes each line with the given wording`() {
        val wording =
            NodeWording(
                line = { node -> "line of ${node.role}" },
                bounds = sampleWording.bounds,
                layer = sampleWording.layer,
            )

        val rows = nodeRowsOf(sampleWindow(sampleNode("label")), context.copy(wording = wording))

        assertEquals(listOf("line of frame", "line of label"), rows.map { row -> row.line })
    }
}
