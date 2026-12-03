package com.mitsinsar.cdb.integration

import java.util.concurrent.TimeUnit

private const val POLL_INTERVAL_MS = 50L

fun <T : Any> awaitValue(
    timeoutMs: Long,
    keepWaiting: () -> Boolean = { true },
    read: () -> T?,
): T? {
    val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs)
    while (keepWaiting() && System.nanoTime() < deadline) {
        val value = read()
        if (value != null) return value
        Thread.sleep(POLL_INTERVAL_MS)
    }
    return null
}

fun awaitCondition(
    timeoutMs: Long,
    keepWaiting: () -> Boolean = { true },
    condition: () -> Boolean,
): Boolean = awaitValue(timeoutMs, keepWaiting) { true.takeIf { condition() } } ?: false
