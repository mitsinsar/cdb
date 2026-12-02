package dev.cdb.protocol.tree

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

private val outerPane = Bounds(0.0, 0.0, 100.0, 100.0)

class ScrollPaneClipTest {
    @Test
    fun `clips the children of a scroll pane to its bounds`() {
        val clip = clipInside(pane(outerPane), clip = null)

        assertEquals(outerPane, clip)
    }

    @Test
    fun `clips the children of a nested scroll pane to both panes`() {
        val inner = pane(Bounds(50.0, 50.0, 100.0, 100.0))

        val clip = clipInside(inner, outerPane)

        assertEquals(Bounds(50.0, 50.0, 50.0, 50.0), clip)
    }

    @Test
    fun `keeps the clip of a node that does not scroll`() {
        val clip = clipInside(sampleNode(role = "panel"), outerPane)

        assertEquals(outerPane, clip)
    }

    @Test
    fun `gives no clip outside any scroll pane`() {
        val clip = clipInside(sampleNode(role = "panel"), clip = null)

        assertNull(clip)
    }

    @Test
    fun `shows the part of bounds inside the clip`() {
        val shown = shownPart(Bounds(80.0, 90.0, 40.0, 20.0), outerPane)

        assertEquals(Bounds(80.0, 90.0, 20.0, 10.0), shown)
    }

    @Test
    fun `shows all of bounds without a clip`() {
        val bounds = Bounds(80.0, 90.0, 40.0, 20.0)

        val shown = shownPart(bounds, clip = null)

        assertEquals(bounds, shown)
    }

    private fun pane(bounds: Bounds): UiNode = sampleNode(role = SCROLL_PANE_ROLE).copy(bounds = bounds)
}
