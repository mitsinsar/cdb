package com.mitsinsar.cdb.cli.progress

private const val LINE_START = "\r"

internal class WaitProgress(
    private val line: (elapsedMs: Long) -> String,
    private val write: (String) -> Unit,
    private val host: ProgressHost,
) {
    fun <T> showWhile(work: () -> T): T {
        val redraws = Redraws(host.nowMs())
        val schedule = host.everySecond(redraws::draw)
        val interruptHook = host.onInterrupt(redraws::finish)
        try {
            return work()
        } finally {
            interruptHook.close()
            schedule.close()
            redraws.finish()
        }
    }

    private inner class Redraws(
        private val startMs: Long,
    ) {
        private var drawnLength = 0
        private var isFinished = false

        @Synchronized
        fun draw() {
            if (isFinished) return
            val text = line(host.nowMs() - startMs)
            if (text.isEmpty()) {
                clear()
                return
            }
            write(LINE_START + text.padEnd(drawnLength))
            drawnLength = text.length
        }

        @Synchronized
        fun finish() {
            isFinished = true
            clear()
        }

        private fun clear() {
            if (drawnLength == 0) return
            write(LINE_START + " ".repeat(drawnLength) + LINE_START)
            drawnLength = 0
        }
    }
}
