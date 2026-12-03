package com.mitsinsar.cdb.cli.quit

import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

internal fun awaitProcessExit(
    pid: Long,
    timeoutMs: Long,
): Boolean {
    val exit = ProcessHandle.of(pid).map(ProcessHandle::onExit).orElse(null) ?: return true
    return try {
        exit.get(timeoutMs, TimeUnit.MILLISECONDS)
        true
    } catch (ignoredStillRunning: TimeoutException) {
        false
    }
}
