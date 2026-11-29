package dev.cdb.cli.wait

import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

private const val REDRAW_INTERVAL_MS = 1_000L
private const val STOP_TIMEOUT_MS = 1_000L
private const val THREAD_NAME = "cdb-wait-progress"
private const val LINE_START = "\r"

internal class WaitProgress(
    private val line: (elapsedMs: Long) -> String,
    private val clock: () -> Long,
    private val write: (String) -> Unit,
) {
    fun <T> showWhile(work: () -> T): T {
        val redraws = Redraws(clock())
        val scheduler = startRedrawing(redraws)
        try {
            return work()
        } finally {
            stopRedrawing(scheduler)
            redraws.clear()
        }
    }

    private fun startRedrawing(redraws: Redraws): ScheduledExecutorService {
        val scheduler = Executors.newSingleThreadScheduledExecutor(::daemonThread)
        scheduler.scheduleAtFixedRate(redraws::draw, REDRAW_INTERVAL_MS, REDRAW_INTERVAL_MS, TimeUnit.MILLISECONDS)
        return scheduler
    }

    private fun stopRedrawing(scheduler: ScheduledExecutorService) {
        scheduler.shutdownNow()
        scheduler.awaitTermination(STOP_TIMEOUT_MS, TimeUnit.MILLISECONDS)
    }

    private inner class Redraws(
        private val startMs: Long,
    ) {
        @Volatile
        private var drawnLength = 0

        fun draw() {
            val text = line(clock() - startMs)
            write(LINE_START + text.padEnd(drawnLength))
            drawnLength = text.length
        }

        fun clear() {
            if (drawnLength == 0) return
            write(LINE_START + " ".repeat(drawnLength) + LINE_START)
        }
    }
}

private fun daemonThread(task: Runnable): Thread = Thread(task, THREAD_NAME).apply { isDaemon = true }
