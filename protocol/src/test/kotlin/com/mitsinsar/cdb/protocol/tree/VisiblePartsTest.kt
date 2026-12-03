package com.mitsinsar.cdb.protocol.tree

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class VisiblePartsTest {
    private val someBounds = Bounds(0.0, 0.0, 10.0, 10.0)
    private val windowBounds = Bounds(0.0, 0.0, 900.0, 400.0)
    private val wideWindowBounds = Bounds(0.0, 0.0, 1200.0, 400.0)

    @Test
    fun `gives the root its own bounds`() {
        val root = nodeAt("panel", Bounds(0.0, 0.0, 300.0, 200.0))

        val placed = placedNodesOf(treeOf(root))

        assertEquals(listOf(Bounds(0.0, 0.0, 300.0, 200.0)), placed.map { node -> node.visiblePart })
    }

    @Test
    fun `clips children by a scroll pane`() {
        val line = nodeAt("label", Bounds(0.0, 80.0, 100.0, 40.0))
        val pane = nodeAt(SCROLL_PANE_ROLE, Bounds(0.0, 0.0, 100.0, 100.0), listOf(line))

        val placed = placedNodesOf(treeOf(pane))

        assertEquals(Bounds(0.0, 80.0, 100.0, 20.0), placed.last().visiblePart)
    }

    @Test
    fun `clips by two nested scroll panes`() {
        val line = nodeAt("label", Bounds(0.0, 0.0, 200.0, 200.0))
        val inner = nodeAt(SCROLL_PANE_ROLE, Bounds(50.0, 50.0, 100.0, 100.0), listOf(line))
        val outer = nodeAt(SCROLL_PANE_ROLE, Bounds(0.0, 0.0, 100.0, 100.0), listOf(inner))

        val placed = placedNodesOf(treeOf(outer))

        assertEquals(Bounds(50.0, 50.0, 50.0, 50.0), placed.last().visiblePart)
    }

    @Test
    fun `gives a node outside its scroll pane an empty visible part`() {
        val line = nodeAt("label", Bounds(0.0, 300.0, 100.0, 40.0))
        val pane = nodeAt(SCROLL_PANE_ROLE, Bounds(0.0, 0.0, 100.0, 100.0), listOf(line))

        val visiblePart = placedNodesOf(treeOf(pane)).last().visiblePart

        assertEquals(0.0, visiblePart.width * visiblePart.height)
    }

    @Test
    fun `keeps the children of a scroll pane whose bounds have no size`() {
        val line = nodeAt("label", Bounds(0.0, 80.0, 100.0, 40.0))
        val pane = nodeAt(SCROLL_PANE_ROLE, Bounds(0.0, 0.0, 0.0, 0.0), listOf(line))

        val placed = placedNodesOf(treeOf(pane))

        assertEquals(Bounds(0.0, 80.0, 100.0, 40.0), placed.last().visiblePart)
    }

    @Test
    fun `numbers paths by child index`() {
        val first = nodeAt("label", someBounds, listOf(nodeAt("text", someBounds)))
        val root = nodeAt("panel", someBounds, listOf(first, nodeAt("label", someBounds)))

        val paths = placedNodesOf(treeOf(root)).map { placed -> placed.path }

        assertEquals(listOf(emptyList(), listOf(0), listOf(0, 0), listOf(1)), paths)
    }

    @Test
    fun `puts deeper nodes first`() {
        val root = nodeAt("panel", someBounds, listOf(nodeAt("label", someBounds, listOf(nodeAt("text", someBounds)))))

        val paths = clickOrderOf(root)

        assertEquals(listOf(listOf(0, 0), listOf(0), emptyList()), paths)
    }

    @Test
    fun `puts a later sibling first at the same depth`() {
        val first = nodeAt("label", someBounds, listOf(nodeAt("text", someBounds)))
        val root = nodeAt("panel", someBounds, listOf(first, nodeAt("label", someBounds)))

        val paths = clickOrderOf(root)

        assertEquals(listOf(listOf(0, 0), listOf(1), listOf(0), emptyList()), paths)
    }

    @Test
    fun `puts a higher layer first whatever its depth`() {
        val content = nodeAt("label", someBounds, listOf(nodeAt("text", someBounds)))
        val popupItem = nodeAt("label", someBounds).copy(layer = NodeLayer(1, LayerKind.POPUP))
        val root = nodeAt("panel", someBounds, listOf(content, popupItem))

        val paths = clickOrderOf(root)

        assertEquals(listOf(listOf(1), listOf(0, 0), listOf(0), emptyList()), paths)
    }

    @Test
    fun `keeps the depth order within a layer`() {
        val popupLayer = NodeLayer(1, LayerKind.POPUP)
        val item = nodeAt("label", someBounds).copy(layer = popupLayer)
        val popup = nodeAt("panel", someBounds, listOf(item)).copy(layer = popupLayer)
        val root = nodeAt("panel", someBounds, listOf(nodeAt("label", someBounds), popup))

        val paths = clickOrderOf(root)

        assertEquals(listOf(listOf(1, 0), listOf(1), listOf(0), emptyList()), paths)
    }

    @Test
    fun `ranks a popup root that spans the window beneath the content`() {
        val popupLayer = NodeLayer(1, LayerKind.POPUP)
        val item = nodeAt("label", Bounds(700.0, 50.0, 100.0, 40.0)).copy(layer = popupLayer)
        val popupRoot = nodeAt("unknown", windowBounds, listOf(item)).copy(layer = popupLayer)
        val content = nodeAt("panel", windowBounds, listOf(nodeAt("label", someBounds)))
        val root = nodeAt("frame", windowBounds, listOf(content, popupRoot))

        assertEquals(listOf(listOf(1, 0), listOf(0, 0), listOf(0), emptyList(), listOf(1)), clickOrderOf(root))
    }

    @Test
    fun `ranks a dialog root that spans the window with its layer`() {
        val dialogLayer = NodeLayer(1, LayerKind.DIALOG)
        val dialogRoot = nodeAt("unknown", windowBounds).copy(layer = dialogLayer)
        val content = nodeAt("panel", windowBounds, listOf(nodeAt("label", someBounds)))
        val root = nodeAt("frame", windowBounds, listOf(content, dialogRoot))

        assertEquals(listOf(listOf(1), listOf(0, 0), listOf(0), emptyList()), clickOrderOf(root))
    }

    @Test
    fun `ranks the element on a popup's edge with its layer at a fractional scale`() {
        val popupLayer = NodeLayer(1, LayerKind.POPUP)
        val left = nodeAt("label", Bounds(268.8, 0.0, 72.8, 40.0)).copy(layer = popupLayer)
        val right = nodeAt("label", Bounds(917.6, 0.0, 72.8, 40.0)).copy(layer = popupLayer)
        val popupRoot = nodeAt("unknown", wideWindowBounds, listOf(left, right)).copy(layer = popupLayer)
        val content = nodeAt("panel", wideWindowBounds, listOf(nodeAt("label", someBounds)))
        val root = nodeAt("frame", wideWindowBounds, listOf(content, popupRoot))

        assertEquals(listOf(listOf(1, 1), listOf(1, 0)), clickOrderOf(root).take(2))
    }

    private fun clickOrderOf(root: UiNode): List<List<Int>> {
        val tree = treeOf(root)
        return topmostFirst(placedNodesOf(tree), layerAreasOf(tree)).map { placed -> placed.path }
    }

    private fun nodeAt(
        role: String,
        bounds: Bounds,
        children: List<UiNode> = emptyList(),
    ): UiNode = sampleNode(role = role, children = children).copy(bounds = bounds)

    private fun treeOf(root: UiNode): WindowTree = WindowTree(index = 0, title = "cdb sample", root = root)
}
