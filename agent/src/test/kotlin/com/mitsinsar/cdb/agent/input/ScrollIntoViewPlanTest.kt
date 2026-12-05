package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.tree.windowOf
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.SCROLL_PANE_ROLE
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val MAX_STEPS = 50

private val viewport = Bounds(x = 100.0, y = 100.0, width = 200.0, height = 200.0)
private val insideViewport = Bounds(x = 150.0, y = 150.0, width = 50.0, height = 20.0)

class ScrollIntoViewPlanTest {
    @Test
    fun `picks the nearest scroll pane that clips the node`() {
        val row = namedNode("Row").withBounds(Bounds(x = 100.0, y = 400.0, width = 50.0, height = 20.0))
        val pane = scrollPane(viewport, row)
        val tree = windowOf(namedNode("Header"), pane)

        assertSame(pane, nearestClippingPane(tree, row))
    }

    @Test
    fun `picks no pane when the node is not inside a scroll pane`() {
        val button = namedNode("Button")

        assertNull(nearestClippingPane(windowOf(button), button))
    }

    @Test
    fun `picks no pane when the pane already shows the whole node`() {
        val row = namedNode("Row").withBounds(insideViewport)

        assertNull(nearestClippingPane(windowOf(scrollPane(viewport, row)), row))
    }

    @Test
    fun `scrolls the inner pane of two nested panes first`() {
        val row = namedNode("Row").withBounds(Bounds(x = 120.0, y = 500.0, width = 50.0, height = 20.0))
        val inner = scrollPane(Bounds(x = 110.0, y = 110.0, width = 100.0, height = 100.0), row)
        val outer = scrollPane(viewport, inner)

        assertSame(inner, nearestClippingPane(windowOf(outer), row))
    }

    @Test
    fun `scrolls the outer pane when the inner pane shows the node but the outer one clips it`() {
        val row = namedNode("Row").withBounds(Bounds(x = 120.0, y = 280.0, width = 50.0, height = 40.0))
        val inner = scrollPane(Bounds(x = 110.0, y = 110.0, width = 100.0, height = 400.0), row)
        val outer = scrollPane(viewport, inner)

        assertSame(outer, nearestClippingPane(windowOf(outer), row))
    }

    @Test
    fun `skips an inner pane that its own outer pane scrolled out`() {
        val row = namedNode("Row").withBounds(Bounds(x = 120.0, y = 900.0, width = 50.0, height = 20.0))
        val inner = scrollPane(Bounds(x = 110.0, y = 800.0, width = 100.0, height = 200.0), row)
        val outer = scrollPane(viewport, inner)

        assertSame(outer, nearestClippingPane(windowOf(outer), row))
    }

    @Test
    fun `reads the viewport of a nested pane as its bounds cut by the outer pane`() {
        val row = namedNode("Row")
        val inner = scrollPane(Bounds(x = 100.0, y = 250.0, width = 200.0, height = 200.0), row)
        val outer = scrollPane(viewport, inner)

        val innerViewport = paneViewport(windowOf(outer), inner)

        assertEquals(Bounds(x = 100.0, y = 250.0, width = 200.0, height = 50.0), innerViewport)
    }

    @Test
    fun `scrolls up toward a node above the viewport`() {
        val node = Bounds(x = 150.0, y = 20.0, width = 50.0, height = 20.0)

        assertEquals(ScrollDirection.UP, scrollDirectionToward(node, viewport))
    }

    @Test
    fun `scrolls down toward a node below`() {
        val node = Bounds(x = 150.0, y = 400.0, width = 50.0, height = 20.0)

        assertEquals(ScrollDirection.DOWN, scrollDirectionToward(node, viewport))
    }

    @Test
    fun `scrolls down toward a node cut off by the bottom edge`() {
        val node = Bounds(x = 150.0, y = 290.0, width = 50.0, height = 20.0)

        assertEquals(ScrollDirection.DOWN, scrollDirectionToward(node, viewport))
    }

    @Test
    fun `scrolls left toward a node before the viewport`() {
        val node = Bounds(x = 0.0, y = 150.0, width = 50.0, height = 20.0)

        assertEquals(ScrollDirection.LEFT, scrollDirectionToward(node, viewport))
    }

    @Test
    fun `scrolls right toward a node after the viewport`() {
        val node = Bounds(x = 500.0, y = 150.0, width = 50.0, height = 20.0)

        assertEquals(ScrollDirection.RIGHT, scrollDirectionToward(node, viewport))
    }

    @Test
    fun `scrolls vertically before horizontally`() {
        val node = Bounds(x = 500.0, y = 400.0, width = 50.0, height = 20.0)

        assertEquals(ScrollDirection.DOWN, scrollDirectionToward(node, viewport))
    }

    @Test
    fun `stops when the node is fully in view`() {
        assertNull(scrollDirectionToward(insideViewport, viewport))
    }

    @Test
    fun `treats a node within a rounding point of the edge as in view`() {
        val node = Bounds(x = 150.0, y = 280.5, width = 50.0, height = 20.0)

        assertNull(scrollDirectionToward(node, viewport))
    }

    @Test
    fun `treats a node larger than the viewport as in view once its centre is inside`() {
        val node = Bounds(x = 150.0, y = 50.0, width = 50.0, height = 400.0)

        assertNull(scrollDirectionToward(node, viewport))
    }

    @Test
    fun `scrolls toward a node larger than the viewport while its centre is outside`() {
        val node = Bounds(x = 150.0, y = 250.0, width = 50.0, height = 400.0)

        assertEquals(ScrollDirection.DOWN, scrollDirectionToward(node, viewport))
    }

    @Test
    fun `scrolls sideways toward a tall node whose centre is beside the viewport`() {
        val node = Bounds(x = 500.0, y = 50.0, width = 50.0, height = 400.0)

        assertEquals(ScrollDirection.RIGHT, scrollDirectionToward(node, viewport))
    }

    @Test
    fun `scrolls toward a node the tree reports as showing but the pane only partly shows`() {
        val row = namedNode("Row").withBounds(Bounds(x = 150.0, y = 250.0, width = 50.0, height = 60.0))
        val pane = scrollPane(viewport, row)

        val direction = scrollDirectionToward(row.bounds, paneViewport(windowOf(pane), pane) ?: viewport)

        assertEquals(ScrollDirection.DOWN, direction)
    }

    @Test
    fun `keeps scrolling when the node moved and steps remain`() {
        val before = Bounds(x = 150.0, y = 400.0, width = 50.0, height = 20.0)
        val after = before.copy(y = 380.0)

        assertTrue(shouldKeepScrolling(NodeMovement(before, after), steps = 3, maxSteps = MAX_STEPS))
    }

    @Test
    fun `keeps scrolling on the first read`() {
        val current = Bounds(x = 150.0, y = 400.0, width = 50.0, height = 20.0)

        assertTrue(shouldKeepScrolling(NodeMovement(previous = null, current), steps = 0, maxSteps = MAX_STEPS))
    }

    @Test
    fun `stops when the node did not move`() {
        val current = Bounds(x = 150.0, y = 400.0, width = 50.0, height = 20.0)

        val movement = NodeMovement(previous = current, current = current)

        assertFalse(shouldKeepScrolling(movement, steps = 3, maxSteps = MAX_STEPS))
    }

    @Test
    fun `stops when the node only jittered by a sub point`() {
        val before = Bounds(x = 150.0, y = 400.0, width = 50.0, height = 20.0)
        val after = before.copy(y = 400.4)

        assertFalse(shouldKeepScrolling(NodeMovement(before, after), steps = 3, maxSteps = MAX_STEPS))
    }

    @Test
    fun `stops at the maximum steps`() {
        val before = Bounds(x = 150.0, y = 400.0, width = 50.0, height = 20.0)
        val after = before.copy(y = 380.0)

        assertFalse(shouldKeepScrolling(NodeMovement(before, after), steps = MAX_STEPS, maxSteps = MAX_STEPS))
    }
}

private fun scrollPane(
    bounds: Bounds,
    vararg children: UiNode,
): UiNode = namedNode("Pane", children.toList(), role = SCROLL_PANE_ROLE).withBounds(bounds)

private fun UiNode.withBounds(bounds: Bounds): UiNode = copy(bounds = bounds)
