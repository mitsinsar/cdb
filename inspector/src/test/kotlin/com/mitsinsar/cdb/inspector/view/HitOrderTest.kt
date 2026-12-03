package com.mitsinsar.cdb.inspector.view

import com.mitsinsar.cdb.inspector.sampleNode
import com.mitsinsar.cdb.inspector.sampleWindow
import com.mitsinsar.cdb.inspector.sampleWording
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.LayerKind
import com.mitsinsar.cdb.protocol.tree.NodeLayer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val windowBounds = Bounds(0.0, 0.0, 900.0, 400.0)

class HitOrderTest {
    private val context = RowContext(ImageSize(width = 900, height = 400, scale = 1.0), sampleWording, emptyMap())

    @Test
    fun `puts deeper rows first`() {
        val tree = sampleWindow(sampleNode("panel", children = listOf(sampleNode("label"))))

        assertEquals(listOf(2, 1, 0), hitOrderOf(tree, nodeRowsOf(tree, context)))
    }

    @Test
    fun `puts later siblings first`() {
        val tree = sampleWindow(sampleNode("label"), sampleNode("label"))

        assertEquals(listOf(2, 1, 0), hitOrderOf(tree, nodeRowsOf(tree, context)))
    }

    @Test
    fun `picks a popup element before a deeper element under it`() {
        val popupItem = sampleNode("label").copy(layer = NodeLayer(1, LayerKind.POPUP))
        val tree = sampleWindow(sampleNode("panel", children = listOf(sampleNode("label"))), popupItem)

        assertEquals(listOf(3, 2, 1, 0), hitOrderOf(tree, nodeRowsOf(tree, context)))
    }

    @Test
    fun `puts a popup root that spans the window after the content`() {
        val popupLayer = NodeLayer(1, LayerKind.POPUP)
        val itemBounds = Bounds(700.0, 50.0, 100.0, 40.0)
        val item = sampleNode("label", name = "Rename").copy(bounds = itemBounds, layer = popupLayer)
        val popupRoot = sampleNode("unknown", children = listOf(item)).copy(bounds = windowBounds, layer = popupLayer)
        val content = sampleNode("panel", children = listOf(sampleNode("push button", name = "Increment")))
        val tree = sampleWindow(content, popupRoot)

        assertEquals(listOf(4, 2, 1, 0, 3), hitOrderOf(tree, nodeRowsOf(tree, context)))
    }

    @Test
    fun `leaves out rows that are not showing or have no area`() {
        val tree = sampleWindow(sampleNode("label"), sampleNode("label"))
        val rows = nodeRowsOf(tree, context)
        val changedRows = listOf(rows[0], rows[1].copy(isShowing = false), rows[2].copy(area = null))

        assertEquals(listOf(0), hitOrderOf(tree, changedRows))
    }
}
