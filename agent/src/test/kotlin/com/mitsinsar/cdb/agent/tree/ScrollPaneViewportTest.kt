package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val SCROLL_PANE = "scroll pane"
private const val LABEL = "label"
private val viewport = Bounds(x = 440.0, y = 48.0, width = 120.0, height = 155.0)

class ScrollPaneViewportTest {
    @Test
    fun `marks a row placed wholly below its scroll pane as scrolled out`() {
        val shown = row("Row 35", y = 186.0)
        val below = row("Row 36", y = 203.0)

        val marked = withRowsOutsideScrollPanesNotShowing(pane(shown, below))

        assertEquals(listOf(shown, scrolledOut(below)), marked.children)
    }

    @Test
    fun `keeps a row the scroll pane shows in part as showing`() {
        val partly = row("Row 41", y = 38.0)

        val marked = withRowsOutsideScrollPanesNotShowing(pane(partly))

        assertEquals(listOf(partly), marked.children)
    }

    @Test
    fun `keeps a child without a size as showing`() {
        val scrollBar = row("scroll bar", y = 0.0).copy(bounds = Bounds(0.0, 0.0, 0.0, 0.0))

        val marked = withRowsOutsideScrollPanesNotShowing(pane(scrollBar))

        assertEquals(listOf(scrollBar), marked.children)
    }

    @Test
    fun `marks everything under a row outside its scroll pane as scrolled out`() {
        val sizeless = row("badge", y = 0.0).copy(bounds = Bounds(0.0, 0.0, 0.0, 0.0))
        val below = row("Row 36", y = 203.0).copy(children = listOf(sizeless))

        val marked = withRowsOutsideScrollPanesNotShowing(pane(below))

        assertEquals(scrolledOut(below).copy(children = listOf(scrolledOut(sizeless))), marked.children.single())
    }

    @Test
    fun `marks a row outside a scroll pane nested deeper in the tree as scrolled out`() {
        val above = row("Row 1", y = 10.0)
        val tree = namedNode(name = null, children = listOf(pane(above)), role = "panel")

        val marked = withRowsOutsideScrollPanesNotShowing(tree)

        assertEquals(listOf(scrolledOut(above)), marked.children.single().children)
    }

    @Test
    fun `marks a row its inner scroll pane shows but the outer one does not as scrolled out`() {
        val hiddenByOuter = row("Row 9", y = 250.0)
        val inner = pane(hiddenByOuter).copy(bounds = Bounds(x = 440.0, y = 150.0, width = 120.0, height = 155.0))

        val marked = withRowsOutsideScrollPanesNotShowing(pane(inner))

        assertEquals(listOf(scrolledOut(hiddenByOuter)), marked.children.single().children)
    }

    @Test
    fun `keeps the rows of a scroll pane whose bounds could not be read as they are`() {
        val unread = pane(row("Row 1", y = 10.0)).copy(bounds = Bounds(0.0, 0.0, 0.0, 0.0))

        val marked = withRowsOutsideScrollPanesNotShowing(unread)

        assertEquals(unread, marked)
    }

    @Test
    fun `leaves an element hidden for another reason under a scrolled-out row unmarked`() {
        val hidden = notShowing(row("badge", y = 203.0))
        val below = row("Row 36", y = 203.0).copy(children = listOf(hidden))

        val marked = withRowsOutsideScrollPanesNotShowing(pane(below))

        assertEquals(listOf(hidden), marked.children.single().children)
    }

    @Test
    fun `keeps nodes outside any scroll pane as they are`() {
        val elsewhere = row("Save", y = 900.0)
        val tree = namedNode(name = null, children = listOf(elsewhere), role = "panel")

        val marked = withRowsOutsideScrollPanesNotShowing(tree)

        assertEquals(tree, marked)
    }

    private fun scrolledOut(node: UiNode): UiNode =
        node.copy(states = node.states - NodeState.SHOWING + NodeState.SCROLLED_OUT)

    private fun pane(vararg rows: UiNode): UiNode =
        namedNode(name = null, children = rows.toList(), role = SCROLL_PANE).copy(bounds = viewport)

    private fun row(
        name: String,
        y: Double,
    ): UiNode = namedNode(name, role = LABEL).copy(bounds = Bounds(x = 440.0, y = y, width = 50.0, height = 17.0))
}
