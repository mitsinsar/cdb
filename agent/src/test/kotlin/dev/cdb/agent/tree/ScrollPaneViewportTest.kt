package dev.cdb.agent.tree

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val SCROLL_PANE = "scroll pane"
private const val LABEL = "label"
private val viewport = Bounds(x = 440.0, y = 48.0, width = 120.0, height = 155.0)

class ScrollPaneViewportTest {
    @Test
    fun `drops a row placed wholly below its scroll pane`() {
        val shown = row("Row 35", y = 186.0)
        val below = row("Row 36", y = 203.0)

        val kept = withoutRowsOutsideScrollPanes(pane(shown, below))

        assertEquals(listOf(shown), kept.children)
    }

    @Test
    fun `keeps a row the scroll pane shows in part`() {
        val partly = row("Row 41", y = 38.0)

        val kept = withoutRowsOutsideScrollPanes(pane(partly))

        assertEquals(listOf(partly), kept.children)
    }

    @Test
    fun `keeps a child without a size`() {
        val scrollBar = row("scroll bar", y = 0.0).copy(bounds = Bounds(0.0, 0.0, 0.0, 0.0))

        val kept = withoutRowsOutsideScrollPanes(pane(scrollBar))

        assertEquals(listOf(scrollBar), kept.children)
    }

    @Test
    fun `drops a row outside a scroll pane nested deeper in the tree`() {
        val above = row("Row 1", y = 10.0)
        val tree = namedNode(name = null, children = listOf(pane(above)), role = "panel")

        val kept = withoutRowsOutsideScrollPanes(tree)

        assertEquals(emptyList<UiNode>(), kept.children.single().children)
    }

    @Test
    fun `drops a row its inner scroll pane shows but the outer one does not`() {
        val hiddenByOuter = row("Row 9", y = 250.0)
        val inner = pane(hiddenByOuter).copy(bounds = Bounds(x = 440.0, y = 150.0, width = 120.0, height = 155.0))

        val kept = withoutRowsOutsideScrollPanes(pane(inner))

        assertEquals(emptyList<UiNode>(), kept.children.single().children)
    }

    @Test
    fun `keeps the rows of a scroll pane whose bounds could not be read`() {
        val unread = pane(row("Row 1", y = 10.0)).copy(bounds = Bounds(0.0, 0.0, 0.0, 0.0))

        val kept = withoutRowsOutsideScrollPanes(unread)

        assertEquals(unread, kept)
    }

    @Test
    fun `keeps nodes outside any scroll pane`() {
        val elsewhere = row("Save", y = 900.0)
        val tree = namedNode(name = null, children = listOf(elsewhere), role = "panel")

        val kept = withoutRowsOutsideScrollPanes(tree)

        assertEquals(tree, kept)
    }

    private fun pane(vararg rows: UiNode): UiNode =
        namedNode(name = null, children = rows.toList(), role = SCROLL_PANE).copy(bounds = viewport)

    private fun row(
        name: String,
        y: Double,
    ): UiNode = namedNode(name, role = LABEL).copy(bounds = Bounds(x = 440.0, y = y, width = 50.0, height = 17.0))
}
