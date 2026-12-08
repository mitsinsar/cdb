package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.tree.Bounds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val viewport = Bounds(x = 0.0, y = 0.0, width = 100.0, height = 100.0)
private val firstContent = listOf(Bounds(x = 0.0, y = 0.0, width = 100.0, height = 20.0))
private val rowTarget = TapTarget.ByText("Row 40", TextMatch.EXACT, index = null)
private val scrolledContent = listOf(Bounds(x = 0.0, y = -20.0, width = 100.0, height = 20.0))

class ScrollProgressTest {
    @Test
    fun `reports shown when the node lies inside the viewport`() {
        val node = nodeAt(Bounds(x = 10.0, y = 10.0, width = 50.0, height = 20.0))

        val decision =
            decideScroll(ScrollObservation(node, viewport, firstContent), previous = emptyList(), ScrollDirection.DOWN)

        assertEquals(ScrollDecision.Shown(node), decision)
    }

    @Test
    fun `scrolls when the node is in the tree but outside the viewport`() {
        val node = nodeAt(Bounds(x = 10.0, y = 150.0, width = 50.0, height = 20.0))

        val decision =
            decideScroll(ScrollObservation(node, viewport, firstContent), previous = emptyList(), ScrollDirection.DOWN)

        assertEquals(ScrollDecision.Scroll, decision)
    }

    @Test
    fun `scrolls when the node is cut off by the edge of the viewport`() {
        val node = nodeAt(Bounds(x = 10.0, y = 90.0, width = 50.0, height = 20.0))

        val decision =
            decideScroll(ScrollObservation(node, viewport, firstContent), previous = emptyList(), ScrollDirection.DOWN)

        assertEquals(ScrollDecision.Scroll, decision)
    }

    @Test
    fun `reports shown when the node overhangs the viewport by a rounded point`() {
        val node = nodeAt(Bounds(x = 10.0, y = 84.0, width = 50.0, height = 17.0))

        val decision =
            decideScroll(ScrollObservation(node, viewport, firstContent), previous = emptyList(), ScrollDirection.DOWN)

        assertEquals(ScrollDecision.Shown(node), decision)
    }

    @Test
    fun `reports shown when a node taller than the viewport has its centre inside`() {
        val node = nodeAt(Bounds(x = 0.0, y = -50.0, width = 100.0, height = 180.0))

        val decision =
            decideScroll(ScrollObservation(node, viewport, firstContent), previous = emptyList(), ScrollDirection.DOWN)

        assertEquals(ScrollDecision.Shown(node), decision)
    }

    @Test
    fun `scrolls back when the node lies behind the scroll direction`() {
        val node = nodeAt(Bounds(x = 10.0, y = -60.0, width = 50.0, height = 20.0))
        val passed = ScrollObservation(node, viewport, firstContent)

        val decision = decideScroll(passed, previous = listOf(passed, passed), ScrollDirection.DOWN)

        assertEquals(ScrollDecision.ScrollBack, decision)
    }

    @Test
    fun `reports the end when two steps change nothing`() {
        val unchanged = ScrollObservation(target = null, viewport, firstContent)

        val decision = decideScroll(unchanged, previous = listOf(unchanged, unchanged), ScrollDirection.DOWN)

        assertEquals(ScrollDecision.EndReached, decision)
    }

    @Test
    fun `keeps scrolling after one step that changes nothing`() {
        val before = ScrollObservation(target = null, viewport, scrolledContent)
        val unchanged = ScrollObservation(target = null, viewport, firstContent)

        val decision = decideScroll(unchanged, previous = listOf(before, unchanged), ScrollDirection.DOWN)

        assertEquals(ScrollDecision.Scroll, decision)
    }

    @Test
    fun `observes the first match that is shown`() {
        val hidden = nodeAt(Bounds(x = 10.0, y = 150.0, width = 50.0, height = 20.0))
        val shown = nodeAt(Bounds(x = 10.0, y = 10.0, width = 50.0, height = 20.0))
        val container = namedNode(name = null, children = listOf(hidden, shown)).copy(bounds = viewport)

        val observation = observeScroll(rowTarget, container)

        assertEquals(shown, observation.target)
    }

    private fun nodeAt(bounds: Bounds) = namedNode("Row 40").copy(bounds = bounds)
}
