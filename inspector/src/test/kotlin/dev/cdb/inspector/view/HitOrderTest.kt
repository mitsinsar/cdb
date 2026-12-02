package dev.cdb.inspector.view

import dev.cdb.inspector.sampleNode
import dev.cdb.inspector.sampleWindow
import dev.cdb.inspector.sampleWording
import dev.cdb.protocol.tree.LayerKind
import dev.cdb.protocol.tree.NodeLayer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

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
    fun `leaves out rows that are not showing or have no area`() {
        val tree = sampleWindow(sampleNode("label"), sampleNode("label"))
        val rows = nodeRowsOf(tree, context)
        val changedRows = listOf(rows[0], rows[1].copy(isShowing = false), rows[2].copy(area = null))

        assertEquals(listOf(0), hitOrderOf(tree, changedRows))
    }
}
