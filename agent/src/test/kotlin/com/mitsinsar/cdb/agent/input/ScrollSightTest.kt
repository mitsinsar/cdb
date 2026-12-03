package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.tree.windowOf
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val viewport = Bounds(x = 0.0, y = 0.0, width = 100.0, height = 100.0)
private val rowTarget = TapTarget.ByText("Row 40", TextMatch.EXACT, index = null)
private val rowInsideViewport =
    namedNode(
        "Row 40",
    ).copy(bounds = Bounds(x = 10.0, y = 10.0, width = 50.0, height = 20.0))

class ScrollSightTest {
    @Test
    fun `sees no target when the only match lies outside the container`() {
        val rows = namedNode(name = null).copy(bounds = viewport, testTag = "rows")
        val container = TapTarget.ByTag("rows", index = null)

        val sight = sightOf(windowsRead(windowOf(rows, rowInsideViewport)), scrollUntil(container))

        assertEquals(null, (sight as ScrollSight.Seen).observation.target)
    }

    @Test
    fun `sees no target when the only match is in another window`() {
        val otherWindow = windowOf(rowInsideViewport).copy(index = 1)

        val sight = sightOf(windowsRead(windowOf(namedNode("Row 1")), otherWindow), scrollUntil(container = null))

        assertEquals(null, (sight as ScrollSight.Seen).observation.target)
    }

    private fun windowsRead(vararg windows: WindowTree) =
        WindowRead.Windows(windows.toList(), hasTestTags = true, isComplete = true, isFocusBeingAnnounced = false)

    private fun scrollUntil(container: TapTarget?) =
        Command.ScrollUntil(
            rowTarget,
            container,
            window = null,
            ScrollDirection.DOWN,
            maxSteps = 50,
            timeoutMs = 1_000L,
        )
}
