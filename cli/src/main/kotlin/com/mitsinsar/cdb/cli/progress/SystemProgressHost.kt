package com.mitsinsar.cdb.cli.progress

import com.mitsinsar.cdb.cli.onShutdown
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

    override fun onInterrupt(action: () -> Unit): AutoCloseable = onShutdown(INTERRUPT_THREAD_NAME, action)
}

private fun daemonThread(task: Runnable): Thread = Thread(task, THREAD_NAME).apply { isDaemon = true }
