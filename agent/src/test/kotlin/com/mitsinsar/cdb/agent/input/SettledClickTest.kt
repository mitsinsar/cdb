package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.agent.wait.RecomposerState
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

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

        settledClick.click(exactText("Continue"), null, TargetWaitRequest(TEST_TARGET_WAIT_MS, ClientLink { false }))

        assertEquals(3, markCount)
    }

    @Test
    fun `clicks a marked element once without waiting`() {
        val treeReader = ScriptedTreeReader(listOf(missingRead))
        val settledClick = settledClickOver(treeReader, recompositionWait)

        settledClick.click(markOn(continueButton), null, TargetWaitRequest(TEST_TARGET_WAIT_MS, ClientLink { false }))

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

        val click =
            settledClick.click(
                exactText("Continue"),
                null,
                TargetWaitRequest(
                    TEST_TARGET_WAIT_MS,
                    ClientLink {
                        false
                    },
                ),
            )

        assertTrue((click as TargetPoint.Refused).error is AgentError.Ambiguous, "Click: $click")
    }

    private fun menuBarItem(
        name: String,
        vararg children: UiNode,
    ): UiNode = namedNode(name, children.toList()).copy(states = setOf(NodeState.ENABLED, NodeState.IN_MENU_BAR))
}
