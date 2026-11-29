package dev.cdb.cli.wait

import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

private const val REDRAW_INTERVAL_MS = 1_000L
private const val STOP_TIMEOUT_MS = 1_000L
private const val THREAD_NAME = "cdb-wait-progress"
private const val INTERRUPT_THREAD_NAME = "cdb-wait-progress-interrupted"

internal class SystemProgressHost(
    private val clock: () -> Long,
) : ProgressHost {
    override fun nowMs(): Long = clock()

    override fun everySecond(action: () -> Unit): AutoCloseable {
        val scheduler = Executors.newSingleThreadScheduledExecutor(::daemonThread)
        scheduler.scheduleAtFixedRate(action, REDRAW_INTERVAL_MS, REDRAW_INTERVAL_MS, TimeUnit.MILLISECONDS)
        return AutoCloseable {
            scheduler.shutdownNow()
            scheduler.awaitTermination(STOP_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        }
    }

    override fun onInterrupt(action: () -> Unit): AutoCloseable {
        val hook = Thread(action, INTERRUPT_THREAD_NAME)
        Runtime.getRuntime().addShutdownHook(hook)
        return AutoCloseable { removeUnlessShuttingDown(hook) }
    }
}

// Removing a hook while the JVM is already shutting down throws; the hook is then running and cleans up itself.
private fun removeUnlessShuttingDown(hook: Thread) {
    try {
        Runtime.getRuntime().removeShutdownHook(hook)
    } catch (ignoredShuttingDown: IllegalStateException) {
        return
    }
}

private fun daemonThread(task: Runnable): Thread = Thread(task, THREAD_NAME).apply { isDaemon = true }
