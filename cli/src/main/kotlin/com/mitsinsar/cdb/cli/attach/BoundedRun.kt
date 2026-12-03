package com.mitsinsar.cdb.cli.attach

import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

private const val ATTACH_THREAD_NAME = "cdb-attach"
private const val SHORTEST_WAIT_MS = 1L

internal fun <T> runWithin(
    timeoutMs: Long,
    action: () -> T,
): Bounded<T> {
    val completion = AtomicReference<Result<T>?>(null)
    val worker = thread(isDaemon = true, name = ATTACH_THREAD_NAME) { completion.set(runCatching(action)) }
    worker.join(timeoutMs.coerceAtLeast(SHORTEST_WAIT_MS))
    val finished = completion.get() ?: return Bounded.TimedOut
    return Bounded.Finished(finished.getOrThrow())
}
