package com.mitsinsar.cdb.inspector.view

import com.mitsinsar.cdb.inspector.sampleNode
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import com.mitsinsar.cdb.protocol.tree.placedNodesOf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class VisibleAreasTest {
    private val windowBounds = Bounds(x = 0.0, y = 0.0, width = 900.0, height = 400.0)
    private val imageAtScaleOne = ImageSize(width = 900, height = 400, scale = 1.0)

    @Test
    fun `gives the whole image for a window-sized root at scale one`() {
        val areas = areasOf(windowOf(), imageAtScaleOne)

        assertEquals(Area(left = 0.0, top = 0.0, width = 100.0, height = 100.0), areas[emptyList()])
    }

    @Test
    fun `scales bounds by two`() {
        val tree = windowOf(nodeAt("label", Bounds(x = 90.0, y = 40.0, width = 180.0, height = 80.0)))

        val areas = areasOf(tree, ImageSize(width = 1800, height = 800, scale = 2.0))

        assertEquals(Area(left = 10.0, top = 10.0, width = 20.0, height = 20.0), areas[listOf(0)])
    }

    @Test
    fun `clips a row by its scroll pane`() {
        val row = nodeAt("label", Bounds(x = 0.0, y = 100.0, width = 900.0, height = 200.0))
        val tree = windowOf(nodeAt("scroll pane", Bounds(x = 0.0, y = 0.0, width = 900.0, height = 200.0), row))

        val areas = areasOf(tree, imageAtScaleOne)

        assertEquals(Area(left = 0.0, top = 25.0, width = 100.0, height = 25.0), areas[listOf(0, 0)])
    }

    @Test
    fun `clips by nested scroll panes`() {
        val row = nodeAt("label", Bounds(x = 0.0, y = 250.0, width = 900.0, height = 100.0))
        val inner = nodeAt("scroll pane", Bounds(x = 0.0, y = 100.0, width = 900.0, height = 300.0), row)
        val tree = windowOf(nodeAt("scroll pane", Bounds(x = 0.0, y = 0.0, width = 900.0, height = 300.0), inner))

        val areas = areasOf(tree, imageAtScaleOne)

        assertEquals(Area(left = 0.0, top = 62.5, width = 100.0, height = 12.5), areas[listOf(0, 0, 0)])
    }

    @Test
    fun `gives no area to a row scrolled out of view`() {
        val row = nodeAt("label", Bounds(x = 0.0, y = 300.0, width = 900.0, height = 50.0))
        val tree = windowOf(nodeAt("scroll pane", Bounds(x = 0.0, y = 0.0, width = 900.0, height = 200.0), row))

        val areas = areasOf(tree, imageAtScaleOne)

        assertNull(areas[listOf(0, 0)])
    }

    @Test
    fun `rounds to two decimals`() {
        val tree = windowOf(nodeAt("label", Bounds(x = 100.0, y = 0.0, width = 100.0, height = 100.0)))

        val areas = areasOf(tree, imageAtScaleOne)

        assertEquals(Area(left = 11.11, top = 0.0, width = 11.11, height = 25.0), areas[listOf(0)])
    }

    private fun areasOf(
        tree: WindowTree,
        image: ImageSize,
    ): Map<List<Int>, Area?> =
        placedNodesOf(tree).associate { placed -> placed.path to areaOf(placed.visiblePart, image) }

    private fun nodeAt(
        role: String,
        bounds: Bounds,
        vararg children: UiNode,
    ): UiNode = sampleNode(role, children = children.toList()).copy(bounds = bounds)

    private fun windowOf(vararg children: UiNode): WindowTree =
        WindowTree(index = 0, title = "Sample", root = nodeAt("frame", windowBounds, *children))
}
