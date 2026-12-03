package com.mitsinsar.cdb.agent.lifecycle

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.startup.UiStartGate
import com.mitsinsar.cdb.agent.startup.quitBeforeUiStart
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.awt.AWTEvent

class QuitCommandTest {
    private val edtRunner = EdtRunner(EDT_TIMEOUT_MS, System::nanoTime)
    private val connectedClient = ClientLink { false }
    private val posted = mutableListOf<AWTEvent>()

    @Test
    fun `posts a closing event to each window`() {
        val events = listOf(ClosingEvent("main"), ClosingEvent("settings"))
        val command = QuitCommand(edtRunner, { events }, posted::add)

        val outcome = command.handle(Command.Quit, connectedClient)

        assertEquals(Outcome.Success(CommandResult.QuitRequested(closedWindows = 2)), outcome)
        assertEquals(events, posted)
    }

    @Test
    fun `answers zero windows when none is showing`() {
        val command = QuitCommand(edtRunner, { emptyList() }, posted::add)

        val outcome = command.handle(Command.Quit, connectedClient)

        assertEquals(Outcome.Success(CommandResult.QuitRequested(closedWindows = 0)), outcome)
        assertEquals(emptyList<AWTEvent>(), posted)
    }

    @Test
    fun `answers zero windows before the UI starts`() {
        val gated =
            UiStartGate {
                false
            }.guard(quitBeforeUiStart) { QuitCommand(edtRunner, { error("no windows") }, posted::add) }

        val outcome = gated.handle(Command.Quit, connectedClient)

        assertEquals(Outcome.Success(CommandResult.QuitRequested(closedWindows = 0)), outcome)
    }

    private class ClosingEvent(
        windowName: String,
    ) : AWTEvent(windowName, 0)
}
