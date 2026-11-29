package dev.cdb.agent.startup

import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class UiStartGateTest {
    private val answerBeforeStart = Outcome.Success(CommandResult.InfoResult("test", windowCount = 0))
    private val handlerOutcome = Outcome.Success(CommandResult.InfoResult("test", windowCount = 1))

    @Test
    fun `answers without creating the handler when the ui has not started`() {
        var createdHandlers = 0
        val gated = UiStartGate { false }.guard(answerBeforeStart) { countingHandler { createdHandlers += 1 } }

        val outcome = gated.handle(Command.Info)

        assertEquals(answerBeforeStart, outcome)
        assertEquals(0, createdHandlers)
    }

    @Test
    fun `hands the command to the handler once the ui has started`() {
        val gated = UiStartGate { true }.guard(answerBeforeStart) { CommandHandler { handlerOutcome } }

        val outcome = gated.handle(Command.Info)

        assertEquals(handlerOutcome, outcome)
    }

    @Test
    fun `creates the handler once across commands`() {
        var createdHandlers = 0
        val gated = UiStartGate { true }.guard(answerBeforeStart) { countingHandler { createdHandlers += 1 } }

        gated.handle(Command.Info)
        gated.handle(Command.Info)

        assertEquals(1, createdHandlers)
    }

    private fun countingHandler(onCreate: () -> Unit): CommandHandler {
        onCreate()
        return CommandHandler { handlerOutcome }
    }
}
