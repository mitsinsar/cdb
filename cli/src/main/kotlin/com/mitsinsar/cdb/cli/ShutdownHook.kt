package com.mitsinsar.cdb.cli

internal fun onShutdown(
    threadName: String,
    action: () -> Unit,
): AutoCloseable {
    val hook = Thread(action, threadName)
    Runtime.getRuntime().addShutdownHook(hook)
    return AutoCloseable { removeUnlessShuttingDown(hook) }
}

// Removing a hook while the JVM is already shutting down throws; the hook is then running and cleans up itself.
private fun removeUnlessShuttingDown(hook: Thread) {
    try {
        Runtime.getRuntime().removeShutdownHook(hook)
    } catch (ignoredShuttingDown: IllegalStateException) {
        return
    }
}
