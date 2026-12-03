package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val LAUNCH_ID = "launch-1"
private const val TIMEOUT_MS = 1_000L
private const val START_MS = 700L

class ReadinessWatchTest {
    @TempDir
    lateinit var home: Path

    private var nowMs = 0L
    private val infoTimeouts = mutableListOf<Long>()

    @Test
    fun `bounds each info request by the time left`() {
        writePortFile(home, samplePortFile(pid = 101, name = "Notes").copy(launchId = LAUNCH_ID))
        val readiness = LaunchReadiness(Until.WINDOW, TIMEOUT_MS) { nowMs }
        val watch =
            ReadinessWatch(allAliveAppDirectory(home), { _, readTimeoutMs -> answerSlowly(readTimeoutMs) }) { _ -> }
        nowMs = START_MS

        watch.await(StartedLaunch(RunningProcess(), LAUNCH_ID), readiness) { _ -> }

        assertEquals(listOf(TIMEOUT_MS - START_MS), infoTimeouts)
    }

    private fun answerSlowly(readTimeoutMs: Long): ClientResult {
        infoTimeouts += readTimeoutMs
        nowMs += readTimeoutMs
        return ClientResult.Unreachable("read timed out")
    }
}
