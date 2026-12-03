package com.mitsinsar.cdb.agent.startup

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class UiStartGateTest {
    private val answerBeforeStart = Outcome.Success(CommandResult.InfoResult("test", windowCount = 0))
    private val handlerOutcome = Outcome.Success(CommandResult.InfoResult("test", windowCount = 1))
    private val connectedClient = ClientLink { false }

    @Test
    fun `answers without creating the handler when the ui has not started`() {
        var createdHandlers = 0
        val gated = UiStartGate { false }.guard(answerBeforeStart) { countingHandler { createdHandlers += 1 } }

        val outcome = gated.handle(Command.Info, connectedClient)

        assertEquals(answerBeforeStart, outcome)
        assertEquals(0, createdHandlers)
    }

    @Test
    fun `hands the command to the handler once the ui has started`() {
        val gated = UiStartGate { true }.guard(answerBeforeStart) { CommandHandler { _, _ -> handlerOutcome } }

        val outcome = gated.handle(Command.Info, connectedClient)

        assertEquals(handlerOutcome, outcome)
    }

    @Test
    fun `creates the handler once across commands`() {
        var createdHandlers = 0
        val gated = UiStartGate { true }.guard(answerBeforeStart) { countingHandler { createdHandlers += 1 } }

        gated.handle(Command.Info, connectedClient)
        gated.handle(Command.Info, connectedClient)

        assertEquals(1, createdHandlers)
    }

    private fun countingHandler(onCreate: () -> Unit): CommandHandler {
        onCreate()
        return CommandHandler { _, _ -> handlerOutcome }
    }
}
