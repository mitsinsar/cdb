package com.mitsinsar.cdb.cli.logcat

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val PID = 4812L
private const val REMAINING_MS = 1_000L
private const val START_MS = 50_000L

class ExitWaitTest {
    private val waits = mutableListOf<Pair<Long, Long>>()

    @Test
    fun `waits at most the time left when a timeout is set`() {
        val awaitExit = awaitExitWithin(::recordWait) { REMAINING_MS }

        awaitExit(PID, AGENT_GONE_EXIT_WAIT_MS)

        assertEquals(listOf(PID to REMAINING_MS), waits)
    }

    @Test
    fun `waits the full time when there is no timeout`() {
        val awaitExit = awaitExitWithin(::recordWait) { null }

        awaitExit(PID, AGENT_GONE_EXIT_WAIT_MS)

        assertEquals(listOf(PID to AGENT_GONE_EXIT_WAIT_MS), waits)
    }

    @Test
    fun `does not wait when the timeout has passed`() {
        val awaitExit = awaitExitWithin(::recordWait) { -REMAINING_MS }

        awaitExit(PID, AGENT_GONE_EXIT_WAIT_MS)

        assertEquals(listOf(PID to 0L), waits)
    }

    @Test
    fun `counts the time left from the start`() {
        var nowMs = START_MS
        val timeLeft = timeLeftOf({ nowMs }, START_MS, REMAINING_MS)

        nowMs += REMAINING_MS / 2

        assertEquals(REMAINING_MS / 2, timeLeft())
    }

    @Test
    fun `has no time limit without a timeout`() {
        val timeLeft = timeLeftOf({ START_MS }, START_MS, timeoutMs = null)

        assertEquals(null, timeLeft())
    }

    private fun recordWait(
        pid: Long,
        waitMs: Long,
    ): Boolean {
        waits += pid to waitMs
        return true
    }
}
