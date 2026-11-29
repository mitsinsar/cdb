package dev.cdb.cli.wait

private const val LINE_START = "\r"

internal class WaitProgress(
    private val line: (elapsedMs: Long) -> String,
    private val write: (String) -> Unit,
    private val host: ProgressHost,
) {
    fun <T> showWhile(work: () -> T): T {
        val redraws = Redraws(host.nowMs())
        val schedule = host.everySecond(redraws::draw)
        try {
            return work()
        } finally {
            schedule.close()
            redraws.clear()
        }
    }

    private inner class Redraws(
        private val startMs: Long,
    ) {
        private var drawnLength = 0

        @Synchronized
        fun draw() {
            val text = line(host.nowMs() - startMs)
            write(LINE_START + text.padEnd(drawnLength))
            drawnLength = text.length
        }

        @Synchronized
        fun clear() {
            if (drawnLength == 0) return
            write(LINE_START + " ".repeat(drawnLength) + LINE_START)
            drawnLength = 0
        }
    }
}
