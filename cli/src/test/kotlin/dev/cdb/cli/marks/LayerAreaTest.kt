package dev.cdb.cli.marks

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.LayerKind
import dev.cdb.protocol.tree.NodeLayer
import dev.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private val windowBounds = Bounds(0.0, 0.0, 400.0, 300.0)
private val menuArea = Bounds(300.0, 0.0, 80.0, 70.0)
private val popupLayer = NodeLayer(1, LayerKind.POPUP)

class LayerAreaTest {
    @Test
    fun `covers the whole window with a dialog`() {
        val dialogLayer = NodeLayer(1, LayerKind.DIALOG)
        val remove = inLayer(markButton("Remove", Bounds(150.0, 120.0, 80.0, 30.0)), dialogLayer)
        val dialog = inLayer(markNode("panel", bounds = Bounds(100.0, 100.0, 200.0, 100.0)), dialogLayer)

        val areas = layerAreasOf(markWindow(dialog.copy(children = listOf(remove))))

        assertEquals(listOf(LayerArea(1, windowBounds)), areas)
    }

    @Test
    fun `covers what a popup's elements span`() {
        val areas = layerAreasOf(markWindow(openMenu(popupRoot(windowBounds))))

        assertEquals(listOf(LayerArea(1, menuArea)), areas)
    }

    @Test
    fun `ignores a popup root that spans the window`() {
        val areas = layerAreasOf(markWindow(openMenu(popupRoot(windowBounds))))

        assertFalse(areas.single().area == windowBounds, "Areas: $areas")
    }

    @Test
    fun `uses the popup root when it has nothing else showing`() {
        val tooltipBounds = Bounds(20.0, 40.0, 90.0, 24.0)
        val tooltip = inLayer(markNode("label", name = "Adds one", bounds = tooltipBounds), popupLayer)

        val areas = layerAreasOf(markWindow(tooltip))

        assertEquals(listOf(LayerArea(1, tooltipBounds)), areas)
    }

    @Test
    fun `finds a box wholly inside a higher layer covered`() {
        val box = Bounds(310.0, 10.0, 40.0, 20.0)

        assertTrue(isCovered(box, ownLayer = 0, areas = listOf(LayerArea(1, menuArea))))
    }

    @Test
    fun `finds a box partly outside the layer uncovered`() {
        val box = Bounds(250.0, 10.0, 100.0, 20.0)

        assertFalse(isCovered(box, ownLayer = 0, areas = listOf(LayerArea(1, menuArea))))
    }

    @Test
    fun `finds nothing covered by its own layer or one below`() {
        val box = Bounds(310.0, 10.0, 40.0, 20.0)
        val areas = listOf(LayerArea(1, menuArea), LayerArea(2, menuArea))

        assertFalse(isCovered(box, ownLayer = 2, areas = areas))
    }

    private fun openMenu(root: UiNode): UiNode {
        val rename = inLayer(markButton("Rename", Bounds(300.0, 0.0, 80.0, 30.0)), popupLayer)
        val archive = inLayer(markButton("Archive", Bounds(300.0, 40.0, 80.0, 30.0)), popupLayer)
        return root.copy(children = listOf(rename, archive))
    }

    private fun popupRoot(bounds: Bounds): UiNode = inLayer(markNode("panel", bounds = bounds), popupLayer)
}
