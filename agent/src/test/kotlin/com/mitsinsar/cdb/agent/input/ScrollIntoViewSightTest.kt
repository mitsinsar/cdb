package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.tree.Point
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val MAX_STEPS = 50
private const val BELOW_PANE_Y = 300.0

private val firstMatch = MatchPick.AtPosition(0)

class ScrollIntoViewSightTest {
    private val request = ScrollIntoViewRequest(exactText("Save"), window = null, MAX_STEPS, client = { false })

    @Test
    fun `sees a scrolled out element below the pane as out of view downward`() {
        val sight = intoViewSightOf(paneReadWithSaveAt(BELOW_PANE_Y), request)

        val panePoint = PanePoint(windowIndex = 0, Point(x = 50.0, y = 50.0))
        assertEquals(
            IntoViewSight.OutOfView(saveRowAt(BELOW_PANE_Y), ScrollDirection.DOWN, panePoint, firstMatch),
            sight,
        )
    }

    @Test
    fun `chooses the showing element over a scrolled out one with the same name`() {
        val showing = namedNode("Save")
        val read = completeReadOf(showing, scrollPane(paneViewport, saveRowAt(BELOW_PANE_Y)))

        val sight = intoViewSightOf(read, request)

        assertEquals(IntoViewSight.InView(showing, firstMatch), sight)
    }

    @Test
    fun `sees a scrolled out element outside any scroll pane as stuck`() {
        val sight = intoViewSightOf(completeReadOf(saveRowAt(BELOW_PANE_Y)), request)

        assertEquals(IntoViewSight.Stuck, sight)
    }

    @Test
    fun `loses the element with the closest names when none matches`() {
        val sight = intoViewSightOf(completeReadOf(namedNode("Sav")), request)

        assertEquals(IntoViewSight.Lost(AgentError.NotFound(listOf("Sav"))), sight)
    }
}
