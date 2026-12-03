package com.mitsinsar.cdb.protocol.tree

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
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
    fun `keeps the clip of a scroll pane whose bounds have no size`() {
        val clip = clipInside(pane(Bounds(0.0, 0.0, 0.0, 0.0)), outerPane)

        assertEquals(outerPane, clip)
    }

    @Test
    fun `clips the children of a node scrolled out to nothing`() {
        val scrolledOut = sampleNode(role = "label").copy(bounds = Bounds(0.0, 200.0, 50.0, 17.0))

        val clip = clipInside(scrolledOut, outerPane)

        assertTrue(isScrolledOut(Bounds(0.0, 0.0, 0.0, 0.0), clip))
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

    @Test
    fun `counts bounds wholly outside the clip as scrolled out`() {
        val isOut = isScrolledOut(Bounds(0.0, 100.0, 50.0, 17.0), outerPane)

        assertTrue(isOut)
    }

    @Test
    fun `does not count bounds the clip shows in part as scrolled out`() {
        val isOut = isScrolledOut(Bounds(0.0, 90.0, 50.0, 17.0), outerPane)

        assertFalse(isOut)
    }

    @Test
    fun `does not count bounds without a size as scrolled out`() {
        val isOut = isScrolledOut(Bounds(0.0, 300.0, 0.0, 0.0), outerPane)

        assertFalse(isOut)
    }

    @Test
    fun `does not count anything as scrolled out without a clip`() {
        val isOut = isScrolledOut(Bounds(0.0, 300.0, 50.0, 17.0), clip = null)

        assertFalse(isOut)
    }

    private fun pane(bounds: Bounds): UiNode = sampleNode(role = SCROLL_PANE_ROLE).copy(bounds = bounds)
}
