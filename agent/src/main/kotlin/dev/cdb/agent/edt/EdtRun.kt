package dev.cdb.agent.edt

import java.util.concurrent.atomic.AtomicBoolean

internal class EdtRun(
    val deadlineNanos: Long,
) {
    private val abandoned = AtomicBoolean(false)

    val isAbandoned: Boolean get() = abandoned.get()

    fun abandon() {
        abandoned.set(true)
    }
}
