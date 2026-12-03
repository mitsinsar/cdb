package com.mitsinsar.cdb.client.connection

import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val BUDGET_MS = 1_000L

class BusyRetryTest {
    private val busy = ClientResult.Answered(Response.Outcome.Failure(AgentError.Busy))
    private val answered = ClientResult.Answered(Response.Outcome.Success(CommandResult.InfoResult("0.1.0", 1)))
    private var nowMs = 0L
    private val pauses = mutableListOf<Long>()
    private val clock = RetryClock(nowMs = { nowMs }, pause = { pauseMs -> pauses += pauseMs.also { nowMs += it } })

    @Test
    fun `sends again while the agent is busy until it answers`() {
        val answers = ArrayDeque(listOf(busy, busy, answered))

        val result = sendWhileBusy(BUDGET_MS, clock) { answers.removeFirst() }

        assertEquals(answered, result)
        assertEquals(listOf(FIRST_BUSY_PAUSE_MS, FIRST_BUSY_PAUSE_MS * 2), pauses)
    }

    @Test
    fun `is unreachable when the agent stays busy for the whole budget`() {
        val result = sendWhileBusy(BUDGET_MS, clock) { busy }

        assertEquals(ClientResult.Unreachable(ConnectionText.AGENT_BUSY), result)
        assertEquals(BUDGET_MS, nowMs)
    }

    @Test
    fun `sends once when the agent is not busy`() {
        var sends = 0

        sendWhileBusy(BUDGET_MS, clock) { answered.also { sends += 1 } }

        assertEquals(1, sends)
    }
}
