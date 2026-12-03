package com.mitsinsar.cdb.protocol.tree

import org.junit.jupiter.api.Assertions.assertEquals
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
    fun `covers only the part of a popup's list its scroll pane shows`() {
        val overflowing = layered("label", Bounds(300.0, 60.0, 80.0, 40.0), popupLayer)
        val list = layered(SCROLL_PANE_ROLE, menuArea, popupLayer).copy(children = listOf(overflowing))

        val areas = layerAreasOf(windowWith(popupRoot(windowBounds).copy(children = listOf(list))))

        assertEquals(listOf(LayerArea(1, menuArea)), areas)
    }

    @Test
    fun `ignores a popup element whose bounds could not be read`() {
        val unreadable = layered("label", Bounds(0.0, 0.0, 0.0, 0.0), popupLayer)
        val menu = openMenu(popupRoot(windowBounds))

        val areas = layerAreasOf(windowWith(menu.copy(children = menu.children + unreadable)))

        assertEquals(listOf(LayerArea(1, menuArea)), areas)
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
