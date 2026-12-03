package com.mitsinsar.cdb.cli.logcat

internal fun awaitExitWithin(
    awaitExit: (Long, Long) -> Boolean,
    remainingMs: () -> Long?,
): (Long, Long) -> Boolean = { pid, waitMs -> awaitExit(pid, boundedWaitMs(waitMs, remainingMs())) }

internal fun boundedWaitMs(
    waitMs: Long,
    remainingMs: Long?,
): Long {
    if (remainingMs == null) return waitMs
    return minOf(waitMs, remainingMs.coerceAtLeast(0L))
}

internal fun timeLeftOf(
    clock: () -> Long,
    startMs: Long,
    timeoutMs: Long?,
): () -> Long? {
    if (timeoutMs == null) return { null }
    return { timeoutMs - (clock() - startMs) }
}
