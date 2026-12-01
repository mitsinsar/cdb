package dev.cdb.cli.logcat

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private class ScriptedReader(
    private val reads: ArrayDeque<LogRead>,
) : LogReader {
    var readCount = 0
        private set

    override fun readNew(): LogRead {
        readCount += 1
        return reads.removeFirstOrNull() ?: LogRead.Lines(emptyList(), emptyList())
    }
}

class LogFollowerTest {
    private var nowMs = 0L
    private val pauses = mutableListOf<Long>()
    private val emitted = mutableListOf<LogRead.Lines>()

    @Test
    fun `stops at the timeout`() {
        val reader = ScriptedReader(ArrayDeque())

        val end = follower(reader).follow(FollowPlan(1_000L)) { read -> emitted += read }

        assertEquals(FollowEnd.TimedOut, end)
        assertEquals(1_000L, nowMs)
        assertEquals(4, reader.readCount)
    }

    @Test
    fun `stops when the app exits`() {
        val last = sampleLine("last words")
        val reader = ScriptedReader(ArrayDeque(listOf(LogRead.Ended(listOf(last), listOf("SampleAppKt exited.")))))

        val end = follower(reader).follow(FollowPlan(null)) { read -> emitted += read }

        assertEquals(FollowEnd.AppExited(listOf("SampleAppKt exited.")), end)
        assertEquals(listOf(LogRead.Lines(listOf(last), emptyList())), emitted)
    }

    @Test
    fun `emits each read`() {
        val first = LogRead.Lines(listOf(sampleLine("one")), emptyList())
        val second = LogRead.Lines(listOf(sampleLine("two")), listOf("a note"))
        val reader = ScriptedReader(ArrayDeque(listOf(first, second)))

        follower(reader).follow(FollowPlan(LOGCAT_POLL_MS * 2)) { read -> emitted += read }

        assertEquals(listOf(first, second), emitted)
    }

    @Test
    fun `never waits past the timeout`() {
        val reader = ScriptedReader(ArrayDeque())

        follower(reader).follow(FollowPlan(600L)) { read -> emitted += read }

        assertEquals(listOf(LOGCAT_POLL_MS, LOGCAT_POLL_MS, 100L), pauses)
    }

    @Test
    fun `stops on a failed read`() {
        val failure = CommandFailure(ExitCode.AGENT_ERROR, "The agent failed.")
        val reader = ScriptedReader(ArrayDeque(listOf(LogRead.Failed(failure))))

        val end = follower(reader).follow(FollowPlan(null)) { read -> emitted += read }

        assertEquals(FollowEnd.Failed(failure), end)
    }

    private fun follower(reader: LogReader): LogFollower =
        LogFollower(reader, clock = { nowMs }) { millis ->
            pauses += millis
            nowMs += millis
        }
}
