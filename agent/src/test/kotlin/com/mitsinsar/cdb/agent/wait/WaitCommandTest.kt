package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WaitCommandTest {
    private val clock = FakeWaitClock()
    private val connectedClient = ClientLink { false }
    private val idle = Outcome.Success(CommandResult.Waited(WaitOutcome.Idle))

    private fun commandWith(checker: WaitChecker) =
        WaitCommand(WaitSlots(1), WaitLoop(clock, clock::sleep), WaitCheckerFactory { checker })

    private fun idleWait(pollMs: Long = 100L) =
        Command.Wait(WaitCondition.Idle, window = null, timeoutMs = 1_000L, pollMs = pollMs, quietForMs = 0L)

    @Test
    fun `turns an exception from a check into an internal error`() {
        val command = commandWith { error("boom") }

        val outcome = command.handle(idleWait(), connectedClient)

        assertEquals(Outcome.Failure(AgentError.Internal("java.lang.IllegalStateException: boom")), outcome)
    }

    @Test
    fun `refuses a poll interval below one millisecond`() {
        val command = commandWith { WaitCheck.IdleRead(true, 0L) }

        val outcome = command.handle(idleWait(pollMs = 0L), connectedClient)

        assertEquals(Outcome.Failure(AgentError.BadRequest(POLL_TOO_SHORT_MESSAGE)), outcome)
    }

    @Test
    fun `refuses a negative timeout`() {
        val command = commandWith { WaitCheck.IdleRead(true, 0L) }

        val outcome = command.handle(idleWait().copy(timeoutMs = -1L), connectedClient)

        assertEquals(Outcome.Failure(AgentError.BadRequest(NEGATIVE_DURATION_MESSAGE)), outcome)
    }

    @Test
    fun `refuses a negative quiet period`() {
        val command = commandWith { WaitCheck.IdleRead(true, 0L) }

        val outcome = command.handle(idleWait().copy(quietForMs = -1L), connectedClient)

        assertEquals(Outcome.Failure(AgentError.BadRequest(NEGATIVE_DURATION_MESSAGE)), outcome)
    }

    @Test
    fun `waits at least the fixed minimum between checks when asked for less`() {
        val command = commandWith { WaitCheck.IdleRead(false, 0L) }

        command.handle(idleWait(pollMs = 5L), connectedClient)

        assertEquals(MIN_POLL_MS * MILLIS, clock.sleeps.first())
    }

    @Test
    fun `frees its slot when the wait ends`() {
        val command = commandWith { WaitCheck.IdleRead(true, 0L) }
        command.handle(idleWait(), connectedClient)

        val outcome = command.handle(idleWait(), connectedClient)

        assertEquals(idle, outcome)
    }

    @Test
    fun `stops checking when the client has disconnected`() {
        var checks = 0
        val command = commandWith { WaitCheck.IdleRead(false, 0L).also { checks++ } }

        command.handle(idleWait(), ClientLink { true })

        assertEquals(0, checks)
    }
}
