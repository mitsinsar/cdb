package com.mitsinsar.cdb.agent

private const val POLL_INTERVAL_MS = 20L
const val AWAIT_TIMEOUT_MS = 10_000L

fun awaitCondition(condition: () -> Boolean): Boolean {
    val deadline = System.nanoTime() + AWAIT_TIMEOUT_MS * NANOS_PER_MILLI
    while (System.nanoTime() < deadline) {
        if (condition()) return true
        Thread.sleep(POLL_INTERVAL_MS)
    }
    return condition()
}

private const val NANOS_PER_MILLI = 1_000_000L
