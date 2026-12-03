package com.mitsinsar.cdb.agent.logs

import java.time.Instant

internal class CaptureParts(
    val buffer: LogBuffer,
    val startedAt: Instant,
) {
    private val removals = ArrayDeque<() -> Unit>()

    fun installed(removal: () -> Unit) {
        removals.addFirst(removal)
    }

    fun removeAll() {
        val failures = removals.mapNotNull { removal -> runCatching(removal).exceptionOrNull() }
        removals.clear()
        val firstFailure = failures.firstOrNull() ?: return
        failures.drop(1).forEach(firstFailure::addSuppressed)
        throw firstFailure
    }
}
