package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.edt.EdtRunner
import java.util.concurrent.TimeUnit

internal const val WINDOW_POLL_MS = 50L
internal const val WINDOW_FOCUS_WAIT_MS = 1_000L
internal const val WINDOW_STATE_WAIT_MS = 2_000L

internal data class WindowWaitClock(
    val nanoTime: () -> Long,
    val pause: (Long) -> Unit,
)

internal class WindowWait(
    private val edtRunner: EdtRunner,
    private val clock: WindowWaitClock,
) {
    fun awaitUntil(
        timeoutMs: Long,
        condition: () -> Boolean,
    ): EdtOutcome<Boolean> = poll(clock.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs), condition)

    private tailrec fun poll(
        deadlineNanos: Long,
        condition: () -> Boolean,
    ): EdtOutcome<Boolean> {
        val check = edtRunner.run { condition() }
        if (check != EdtOutcome.Done(false) || clock.nanoTime() >= deadlineNanos) return check
        clock.pause(WINDOW_POLL_MS)
        return poll(deadlineNanos, condition)
    }
}
