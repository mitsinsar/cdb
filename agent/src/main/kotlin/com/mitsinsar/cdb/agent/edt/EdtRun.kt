package com.mitsinsar.cdb.agent.edt

import java.util.concurrent.atomic.AtomicReference

private enum class RunState { RUNNING, COMMITTED, ABANDONED }

internal class EdtRun(
    val deadlineNanos: Long,
) {
    private val state = AtomicReference(RunState.RUNNING)

    val isAbandoned: Boolean get() = state.get() == RunState.ABANDONED

    fun tryCommit(): Boolean = state.compareAndSet(RunState.RUNNING, RunState.COMMITTED)

    fun tryAbandon(): Boolean = state.compareAndSet(RunState.RUNNING, RunState.ABANDONED)
}
