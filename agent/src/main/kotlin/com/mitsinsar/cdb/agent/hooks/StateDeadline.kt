package com.mitsinsar.cdb.agent.hooks

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import java.util.concurrent.TimeUnit

// A reader started just before the deadline can hold the UI thread for one more EDT_TIMEOUT_MS, so the whole command
// answers within STATE_DEADLINE_MS + EDT_TIMEOUT_MS, inside the client's hook read timeout (HOOK_ANSWER_MARGIN_MS).
internal const val STATE_DEADLINE_MS = 2 * EDT_TIMEOUT_MS

internal class StateDeadline private constructor(
    private val endNanos: Long,
    private val nanoTime: () -> Long,
) {
    fun hasPassed(): Boolean = nanoTime() - endNanos >= 0

    companion object {
        fun startingNow(nanoTime: () -> Long): StateDeadline =
            StateDeadline(nanoTime() + TimeUnit.MILLISECONDS.toNanos(STATE_DEADLINE_MS), nanoTime)
    }
}
