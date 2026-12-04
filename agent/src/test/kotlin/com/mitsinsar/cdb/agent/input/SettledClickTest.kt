package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.agent.wait.RecomposerState
import org.junit.jupiter.api.Assertions.assertEquals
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
}
