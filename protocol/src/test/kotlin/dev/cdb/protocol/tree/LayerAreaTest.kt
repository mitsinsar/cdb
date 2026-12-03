package dev.cdb.protocol.tree

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

private val windowBounds = Bounds(0.0, 0.0, 400.0, 300.0)
private val menuArea = Bounds(300.0, 0.0, 80.0, 70.0)
private val popupLayer = NodeLayer(1, LayerKind.POPUP)

class LayerAreaTest {
    @Test
    fun `covers the whole window with a dialog`() {
        val dialogLayer = NodeLayer(1, LayerKind.DIALOG)
        val remove = layered("push button", Bounds(150.0, 120.0, 80.0, 30.0), dialogLayer)
        val dialog = layered("panel", Bounds(100.0, 100.0, 200.0, 100.0), dialogLayer)

        val areas = layerAreasOf(windowWith(dialog.copy(children = listOf(remove))))

        assertEquals(listOf(LayerArea(1, windowBounds)), areas)
    }

    @Test
    fun `covers what a popup's elements span`() {
        val areas = layerAreasOf(windowWith(openMenu(popupRoot(windowBounds))))

        assertEquals(listOf(LayerArea(1, menuArea)), areas)
    }

    @Test
    fun `ignores a popup root that spans the window`() {
        val areas = layerAreasOf(windowWith(openMenu(popupRoot(windowBounds))))

        assertFalse(areas.single().area == windowBounds, "Areas: $areas")
    }

    @Test
    fun `uses the popup root when it has nothing else showing`() {
        val tooltipBounds = Bounds(20.0, 40.0, 90.0, 24.0)
        val tooltip = layered("label", tooltipBounds, popupLayer)

        val areas = layerAreasOf(windowWith(tooltip))

        assertEquals(listOf(LayerArea(1, tooltipBounds)), areas)
    }

    private fun openMenu(root: UiNode): UiNode {
        val rename = layered("push button", Bounds(300.0, 0.0, 80.0, 30.0), popupLayer)
        val archive = layered("push button", Bounds(300.0, 40.0, 80.0, 30.0), popupLayer)
        return root.copy(children = listOf(rename, archive))
    }

    private fun popupRoot(bounds: Bounds): UiNode = layered("panel", bounds, popupLayer)

    private fun layered(
        role: String,
        bounds: Bounds,
        layer: NodeLayer,
    ): UiNode = sampleNode(role = role).copy(bounds = bounds, layer = layer)

    private fun windowWith(vararg children: UiNode): WindowTree {
        val frame = sampleNode(role = "frame", name = "Main").copy(bounds = windowBounds, children = children.toList())
        return WindowTree(index = 0, title = "Main", root = frame)
    }
}
