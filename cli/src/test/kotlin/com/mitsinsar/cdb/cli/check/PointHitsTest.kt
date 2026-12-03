package com.mitsinsar.cdb.cli.check

import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.LayerKind
import com.mitsinsar.cdb.protocol.tree.NodeLayer
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.Point
import com.mitsinsar.cdb.protocol.tree.SCROLL_PANE_ROLE
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PointHitsTest {
    private val windowBounds = Bounds(0.0, 0.0, 900.0, 400.0)
    private val buttonBounds = Bounds(10.0, 20.0, 100.0, 40.0)
    private val popupLayer = NodeLayer(1, LayerKind.POPUP)

    @Test
    fun `lists the deepest element first`() {
        val label = nodeAt("label", "Save", buttonBounds)
        val button = nodeAt("push button", "Save", buttonBounds).copy(children = listOf(label))

        val hits = nodesAt(windowWith(panelWith(button)), Point(50.0, 40.0))

        assertEquals(listOf("label", "push button", "panel"), hits.map { node -> node.role })
    }

    @Test
    fun `lists a later sibling first at the same depth`() {
        val below = nodeAt("label", "Below", buttonBounds)
        val above = nodeAt("label", "Above", buttonBounds)

        val hits = nodesAt(windowWith(panelWith(below, above)), Point(50.0, 40.0))

        assertEquals(listOf("Above", "Below", "Panel"), hits.map { node -> node.name })
    }

    @Test
    fun `includes a point on the edge`() {
        val button = nodeAt("push button", "Save", buttonBounds)

        val hits = nodesAt(windowWith(panelWith(button)), Point(110.0, 60.0))

        assertEquals("Save", hits.first().name)
    }

    @Test
    fun `leaves out an element clipped by its scroll pane`() {
        val line = nodeAt("label", "Line 20", Bounds(0.0, 150.0, 200.0, 20.0))
        val pane = nodeAt(SCROLL_PANE_ROLE, "Lines", Bounds(0.0, 0.0, 200.0, 100.0)).copy(children = listOf(line))

        val hits = nodesAt(windowWith(panelWith(pane)), Point(50.0, 160.0))

        assertEquals(listOf("Panel"), hits.map { node -> node.name })
    }

    @Test
    fun `leaves out elements that are not showing`() {
        val hidden = nodeAt("push button", "Save", buttonBounds).copy(states = setOf(NodeState.ENABLED))

        val hits = nodesAt(windowWith(panelWith(hidden)), Point(50.0, 40.0))

        assertEquals(listOf("Panel"), hits.map { node -> node.name })
    }

    @Test
    fun `leaves out window level roles`() {
        val hits = nodesAt(windowWith(panelWith()), Point(50.0, 40.0))

        assertEquals(listOf("panel"), hits.map { node -> node.role })
    }

    @Test
    fun `finds nothing outside the window`() {
        val hits = nodesAt(windowWith(panelWith()), Point(950.0, 20.0))

        assertEquals(emptyList<UiNode>(), hits)
    }

    @Test
    fun `drops the children of each element`() {
        val label = nodeAt("label", "Save", buttonBounds)
        val button = nodeAt("push button", "Save", buttonBounds).copy(children = listOf(label))

        val hits = nodesAt(windowWith(panelWith(button)), Point(50.0, 40.0))

        assertEquals(emptyList<UiNode>(), hits.flatMap { node -> node.children })
    }

    @Test
    fun `lists a popup element before the deeper content under it`() {
        val label = nodeAt("label", "Save", buttonBounds)
        val button = nodeAt("push button", "Save", buttonBounds).copy(children = listOf(label))
        val rename = nodeAt("push button", "Rename", buttonBounds).copy(layer = popupLayer)

        val hits = nodesAt(windowWith(panelWith(button, rename)), Point(50.0, 40.0))

        assertEquals("Rename", hits.first().name)
    }

    @Test
    fun `lists the content element first beside an open popup whose root spans the window`() {
        val save = nodeAt("push button", "Save", buttonBounds)
        val rename = nodeAt("label", "Rename", Bounds(700.0, 50.0, 100.0, 40.0)).copy(layer = popupLayer)
        val popupRoot = nodeAt("unknown", null, windowBounds).copy(layer = popupLayer, children = listOf(rename))

        val hits = nodesAt(windowWith(panelWith(save, popupRoot)), Point(50.0, 40.0))

        assertEquals("Save", hits.first().name)
    }

    private fun nodeAt(
        role: String,
        name: String?,
        bounds: Bounds,
    ): UiNode = sampleNode(name = name).copy(role = role, bounds = bounds)

    private fun panelWith(vararg children: UiNode): UiNode =
        nodeAt("panel", "Panel", windowBounds).copy(children = children.toList())

    private fun windowWith(content: UiNode): WindowTree {
        val rootPane = nodeAt("root pane", null, windowBounds).copy(children = listOf(content))
        val frame = nodeAt("frame", "cdb sample", windowBounds).copy(children = listOf(rootPane))
        return WindowTree(0, "cdb sample", frame)
    }
}
