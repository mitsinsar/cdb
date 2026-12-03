package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.FocusAnnouncementRetry
import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SCROLL_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import java.awt.EventQueue

private const val TIMEOUT_MS = 1_000L

class ScrollCommandTest {
    private var hasReadTree = false
    private val treeReader =
        TreeReader { _, _ ->
            hasReadTree = true
            error("The tree must not be read for a refused scroll")
        }
    private val events = PointerEvents({ EventQueue() }, { 0L })
    private val edtTargetPointer =
        EdtTargetPointer(
            EdtRunner(TIMEOUT_MS, System::nanoTime),
            TargetPointer(PointerPlanner(treeReader), events),
            FocusAnnouncementRetry({ 0L }, { }),
        )
    private val wheelSteps =
        WheelSteps(events, RecompositionWait({ RecomposerRead.Unavailable }, { 0L }, { }), rotationPerStep = 1)
    private val command = ScrollCommand(edtTargetPointer, wheelSteps)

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

    private fun scrollOf(steps: Int) = Command.Scroll(container = null, window = null, ScrollDirection.DOWN, steps)
}
