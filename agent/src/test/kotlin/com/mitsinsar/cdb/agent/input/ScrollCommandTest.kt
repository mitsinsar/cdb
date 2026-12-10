package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SCROLL_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.EventQueue

class ScrollCommandTest {
    private var hasReadTree = false
    private val treeReader =
        TreeReader { _, _ ->
            hasReadTree = true
            error("The tree must not be read for a refused scroll")
        }
    private val events = PointerEvents({ EventQueue() }, { 0L })
    private val wheelSteps =
        WheelSteps(events, RecompositionWait({ RecomposerRead.Unavailable }, { 0L }, { }), stepRotation = { 1.0 })
    private val command = ScrollCommand(edtTargetPointerOver(treeReader), wheelSteps)

    @Test
    fun `refuses more steps than the limit before pointing`() {
        val outcome = command.handle(scrollOf(SCROLL_MAX_STEPS + 1), ClientLink { false })

        assertEquals(Outcome.Failure(AgentError.BadRequest("Scrolling 101 steps is outside 1..100 steps")), outcome)
        assertFalse(hasReadTree)
    }

    @Test
    fun `refuses zero steps before pointing`() {
        val outcome = command.handle(scrollOf(0), ClientLink { false })

        assertEquals(Outcome.Failure(AgentError.BadRequest("Scrolling 0 steps is outside 1..100 steps")), outcome)
        assertFalse(hasReadTree)
    }

    @Test
    fun `waits for the container to appear`() {
        val reader = ScriptedTreeReader(listOf(completeReadOf(namedNode("Lis"))))
        val waitingCommand = ScrollCommand(edtTargetPointerOver(reader), wheelSteps)
        val scroll = Command.Scroll(exactText("List"), null, ScrollDirection.DOWN, steps = 1, TEST_TARGET_WAIT_MS)

        val outcome = waitingCommand.handle(scroll, ClientLink { false })

        assertEquals(Outcome.Failure(AgentError.NotFound(listOf("Lis"))), outcome)
        assertTrue(reader.readCount > 1, "Reads: ${reader.readCount}")
    }

    private fun scrollOf(steps: Int) = Command.Scroll(container = null, window = null, ScrollDirection.DOWN, steps)
}
