package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val LESS_THAN_A_PIXEL = 0.6
private const val TWO_PIXELS = 2.0

class MarkMatchingTest {
    private val saveBounds = Bounds(x = 10.0, y = 10.0, width = 100.0, height = 40.0)
    private val save = nodeAt("Save", saveBounds)

    private fun nodeAt(
        name: String?,
        bounds: Bounds,
        role: String = "push button",
    ): UiNode = namedNode(name, role = role).copy(bounds = bounds)

    private fun windowWith(vararg nodes: UiNode): List<WindowTree> {
        val root = nodeAt(null, Bounds(0.0, 0.0, 400.0, 400.0), "frame").copy(children = nodes.toList())
        return listOf(WindowTree(0, "Main", root))
    }

    private fun markOf(node: UiNode): TapTarget.ByMark =
        TapTarget.ByMark(1, MarkedElement(node.role, node.name, node.testTag, node.windowIndex, node.bounds))

    private fun shifted(
        node: UiNode,
        distance: Double,
    ): UiNode = node.copy(bounds = node.bounds.copy(x = node.bounds.x + distance))

    @Test
    fun `matches the same element`() {
        val matches = findMatches(windowWith(save), markOf(save))

        assertEquals(listOf(save), matches)
    }

    @Test
    fun `matches an element moved by less than a pixel`() {
        val moved = shifted(save, LESS_THAN_A_PIXEL)

        val matches = findMatches(windowWith(moved), markOf(save))

        assertEquals(listOf(moved), matches)
    }

    @Test
    fun `misses an element moved by two pixels`() {
        val matches = findMatches(windowWith(shifted(save, TWO_PIXELS)), markOf(save))

        assertEquals(emptyList<UiNode>(), matches)
    }

    @Test
    fun `misses an element whose name changed`() {
        val matches = findMatches(windowWith(save.copy(name = "Saved")), markOf(save))

        assertEquals(emptyList<UiNode>(), matches)
    }

    @Test
    fun `matches whatever the value and states`() {
        val typedInto = save.copy(value = "Ada", states = setOf(NodeState.FOCUSED, NodeState.SHOWING))

        val matches = findMatches(windowWith(typedInto), markOf(save))

        assertEquals(listOf(typedInto), matches)
    }

    @Test
    fun `misses an element in another window`() {
        val inSecondWindow = save.copy(windowIndex = 1)
        val windows = listOf(WindowTree(1, "Second", inSecondWindow))

        val matches = findMatches(windows, markOf(save))

        assertEquals(emptyList<UiNode>(), matches)
    }

    @Test
    fun `takes the first of two identical elements`() {
        val wrapper = save.copy(description = "wrapper")
        val inner = save.copy(description = "inner")
        val mark = markOf(save)

        val choice = chooseNode(findMatches(windowWith(wrapper, inner), mark), indexOf(mark))

        assertEquals(NodeChoice.Chosen(wrapper), choice)
    }

    @Test
    fun `names what is at the mark's centre innermost first`() {
        val label = nodeAt("Save text", saveBounds, role = "label")
        val button = save.copy(children = listOf(label))
        val form = nodeAt("Form", Bounds(0.0, 0.0, 200.0, 200.0), role = "panel").copy(children = listOf(button))

        val names = namesAtMark(windowWith(form), markOf(save).element)

        assertEquals(listOf("Save text", "Save", "Form"), names)
    }

    @Test
    fun `names nothing when nothing is at the centre`() {
        val outside = markOf(save.copy(bounds = Bounds(500.0, 500.0, 20.0, 20.0))).element

        val names = namesAtMark(windowWith(save), outside)

        assertEquals(emptyList<String>(), names)
    }
}
