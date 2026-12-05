package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.agent.wait.RecomposerState
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val BELOW_PANE_Y = 300.0
private const val INSIDE_PANE_Y = 50.0

class SettledClickTest {
    private val missingRead = completeReadOf(namedNode("Continu"))
    private var markCount = 0
    private val countingRecomposer =
        RecomposerState {
            markCount++
            RecomposerRead.Unavailable
        }
    private val recompositionWait = RecompositionWait(countingRecomposer, nanoTime = { 0L }, sleepNanos = {})

    @Test
    fun `marks the recomposition count again before each click attempt`() {
        val treeReader =
            ScriptedTreeReader(listOf(missingRead, missingRead, completeReadOf(continueButton, continueButton)))
        val settledClick = settledClickOver(treeReader, recompositionWait)

        settledClick.click(clickRequest(exactText("Continue")))

        assertEquals(3, markCount)
    }

    @Test
    fun `clicks a marked element once without waiting`() {
        val treeReader = ScriptedTreeReader(listOf(missingRead))
        val settledClick = settledClickOver(treeReader, recompositionWait)

        settledClick.click(clickRequest(markOn(continueButton)))

        assertEquals(1, treeReader.readCount)
    }

    @Test
    fun `waits for the element to click although a menu bar item has its name`() {
        val menuBar = menuBarItem("File", menuBarItem("Continue"))
        val withoutButton = completeReadOf(menuBar)
        val treeReader =
            ScriptedTreeReader(
                listOf(withoutButton, withoutButton, completeReadOf(menuBar, continueButton, continueButton)),
            )
        val settledClick = settledClickOver(treeReader, recompositionWait, ScreenMenuBars { true })

        val click = settledClick.click(clickRequest(exactText("Continue")))

        assertTrue((click as TargetPoint.Refused).error is AgentError.Ambiguous, "Click: $click")
    }

    @Test
    fun `answers still scrolled out without clicking when the pane cannot bring it into view`() {
        val treeReader = ScriptedTreeReader(listOf(paneReadWithSaveAt(BELOW_PANE_Y)))
        val settledClick = settledClickOver(treeReader, recompositionWait)

        val click = settledClick.click(clickRequest(exactText("Save")))

        assertEquals(TargetPoint.Refused(stillScrolledOutError(1)), click)
    }

    @Test
    fun `answers that the client left when it leaves while the target scrolls into view`() {
        val input = RecordedInput()
        val reads = listOf(BELOW_PANE_Y, BELOW_PANE_Y, INSIDE_PANE_Y).map(::paneReadWithSaveAt)
        val treeReader = ScriptedTreeReader(reads)
        val inViewPointer = InViewPointer(edtTargetPointerOver(treeReader), scrollIntoViewOver(treeReader, input))
        val settledClick = SettledClick(inViewPointer, recompositionWait, instantTargetWait())

        val click = settledClick.click(clickRequest(exactText("Save"), ClientLink { input.wheelCount > 0 }))

        assertEquals(TargetPoint.Refused(clientLeftScrollingError(1)), click)
    }

    private fun clickRequest(
        target: TapTarget,
        client: ClientLink = ClientLink { false },
    ): PointerRequest =
        PointerRequest(
            target,
            window = null,
            TAP_GESTURE,
            TargetWaitRequest(TEST_TARGET_WAIT_MS, client),
            scrollIntoView = true,
        )

    private fun menuBarItem(
        name: String,
        vararg children: UiNode,
    ): UiNode = namedNode(name, children.toList()).copy(states = setOf(NodeState.ENABLED, NodeState.IN_MENU_BAR))
}
