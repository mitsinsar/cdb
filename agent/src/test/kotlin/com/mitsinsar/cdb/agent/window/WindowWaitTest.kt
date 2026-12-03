package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.edt.EdtRunner
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val TIMEOUT_MS = 200L
private const val POLLS_UNTIL_HELD = 3

class WindowWaitTest {
    private val clock = FakeWindowClock()
    private val wait = WindowWait(EdtRunner(EDT_TIMEOUT_MS, System::nanoTime), clock.windowWaitClock)

    @Test
    fun `stops at once when the condition holds`() {
        var polls = 0

        val outcome =
            wait.awaitUntil(TIMEOUT_MS) {
                polls++
                true
            }

        assertEquals(EdtOutcome.Done(true), outcome)
        assertEquals(1, polls)
        assertEquals(emptyList<Long>(), clock.pauses)
    }

    @Test
    fun `stops on the poll where the condition first holds`() {
        var polls = 0

        val outcome =
            wait.awaitUntil(TIMEOUT_MS) {
                polls++
                polls == POLLS_UNTIL_HELD
            }

        assertEquals(EdtOutcome.Done(true), outcome)
        assertEquals(POLLS_UNTIL_HELD, polls)
        assertEquals(List(POLLS_UNTIL_HELD - 1) { WINDOW_POLL_MS }, clock.pauses)
    }

    @Test
    fun `gives up after the timeout`() {
        var polls = 0

        val outcome =
            wait.awaitUntil(TIMEOUT_MS) {
                polls++
                false
            }

        assertEquals(EdtOutcome.Done(false), outcome)
        assertEquals(TIMEOUT_MS / WINDOW_POLL_MS + 1, polls.toLong())
        assertEquals(TIMEOUT_MS, clock.pauses.sum())
    }
}
