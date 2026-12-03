package com.mitsinsar.cdb.agent.logs

import java.util.concurrent.ScheduledFuture
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit

internal const val LEASE_THREAD_NAME = "cdb-logs-lease"

internal interface LeaseTimer {
    fun schedule(
        delayMs: Long,
        task: () -> Unit,
    )

    fun cancel()

    fun shutdown()
}

internal class ExecutorLeaseTimer : LeaseTimer {
    private val executor =
        ScheduledThreadPoolExecutor(1) { runnable -> Thread(runnable, LEASE_THREAD_NAME).apply { isDaemon = true } }
            .apply { removeOnCancelPolicy = true }

    @Volatile
    private var scheduled: ScheduledFuture<*>? = null

    override fun schedule(
        delayMs: Long,
        task: () -> Unit,
    ) {
        scheduled = executor.schedule(task, delayMs, TimeUnit.MILLISECONDS)
    }

    override fun cancel() {
        scheduled?.cancel(false)
    }

    override fun shutdown() {
        executor.shutdown()
    }
}
