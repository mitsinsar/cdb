package com.mitsinsar.cdb.inspector.view

import com.mitsinsar.cdb.inspector.NodeWording
import com.mitsinsar.cdb.inspector.sampleNode
import com.mitsinsar.cdb.inspector.sampleWording
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.LayerKind
import com.mitsinsar.cdb.protocol.tree.NodeLayer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PropertyRowsTest {
    private val fullNode =
        sampleNode("text", name = "Password").copy(
            description = "Your password",
            value = "••••",
            testTag = "password",
        )
    private val visiblePart = Bounds(x = 10.0, y = 20.0, width = 40.0, height = 10.0)

    @Test
    fun `lists only values the node has`() {
        val rows = propertyRowsOf(sampleNode("push button", name = "Save"), null, sampleWording)

        assertEquals(listOf("Role", "Name", "States", "Bounds", "Window"), rows.map { row -> row.first })
    }

    @Test
    fun `labels rows in a fixed order`() {
        val rows = propertyRowsOf(fullNode, visiblePart, sampleWording)

        val expected =
            listOf("Role", "Name", "Description", "Value", "Test tag", "States", "Bounds", "Visible part", "Window")
        assertEquals(expected, rows.map { row -> row.first })
    }

    @Test
    fun `passes a masked value through`() {
        val rows = propertyRowsOf(fullNode, visiblePart, sampleWording)

        assertTrue("Value" to "••••" in rows)
    }

    @Test
    fun `writes bounds and the visible part with the given wording`() {
        val wording =
            NodeWording(
                line = sampleWording.line,
                bounds = { bounds -> "box ${bounds.height}" },
                layer = sampleWording.layer,
            )

        val rows = propertyRowsOf(fullNode, visiblePart, wording).toMap()

        assertEquals(listOf("box 30.0", "box 10.0"), listOf(rows["Bounds"], rows["Visible part"]))
    }

    @Test
    fun `shows the layer of an element inside one`() {
        val item = sampleNode("push button", name = "Rename").copy(layer = NodeLayer(1, LayerKind.POPUP))

        val rows = propertyRowsOf(item, null, sampleWording)

        assertEquals(listOf("Window" to "0", "Layer" to "POPUP 1"), rows.takeLast(2))
    }

    @Test
    fun `leaves out the layer of an element outside any`() {
        val rows = propertyRowsOf(sampleNode("push button", name = "Increment"), null, sampleWording)

        assertTrue(rows.none { row -> row.first == "Layer" }, "Rows: $rows")
    }
}
