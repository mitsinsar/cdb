package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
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
    private val neverStop: (Int) -> Boolean = { false }

    @Test
    fun `stops at the timeout`() {
        val reader = ScriptedReader(ArrayDeque())

        val end = follower(reader).follow(FollowPlan(1_000L), ::emit, neverStop)

        assertEquals(FollowEnd.TimedOut(1_000L), end)
        assertEquals(1_000L, nowMs)
        assertEquals(4, reader.readCount)
    }

    @Test
    fun `stops when the app exits`() {
        val last = sampleLine("last words")
        val reader = ScriptedReader(ArrayDeque(listOf(LogRead.Ended(listOf(last), listOf("SampleAppKt exited.")))))

        val end = follower(reader).follow(FollowPlan(null), ::emit, neverStop)

        assertEquals(FollowEnd.AppExited(listOf("SampleAppKt exited.")), end)
        assertEquals(listOf(LogRead.Lines(listOf(last), emptyList())), emitted)
    }

    @Test
    fun `emits each read`() {
        val first = LogRead.Lines(listOf(sampleLine("one")), emptyList())
        val second = LogRead.Lines(listOf(sampleLine("two")), listOf("a note"))
        val reader = ScriptedReader(ArrayDeque(listOf(first, second)))

        follower(reader).follow(FollowPlan(LOGCAT_POLL_MS * 2), ::emit, neverStop)

        assertEquals(listOf(first, second), emitted)
    }

    @Test
    fun `never waits past the timeout`() {
        val reader = ScriptedReader(ArrayDeque())

        follower(reader).follow(FollowPlan(600L), ::emit, neverStop)

        assertEquals(listOf(LOGCAT_POLL_MS, LOGCAT_POLL_MS, 100L), pauses)
    }

    @Test
    fun `stops on a failed read`() {
        val failure = CommandFailure(ExitCode.AGENT_ERROR, "The agent failed.")
        val reader = ScriptedReader(ArrayDeque(listOf(LogRead.Failed(failure))))

        val end = follower(reader).follow(FollowPlan(null), ::emit, neverStop)

        assertEquals(FollowEnd.Failed(failure), end)
    }

    @Test
    fun `stops after the batch that meets the stop condition`() {
        val matching = LogRead.Lines(listOf(sampleLine("Saved"), sampleLine("Saved again")), emptyList())
        val later = LogRead.Lines(listOf(sampleLine("later")), emptyList())
        val reader = ScriptedReader(ArrayDeque(listOf(LogRead.Lines(emptyList(), emptyList()), matching, later)))

        val end = follower(reader).follow(FollowPlan(null), ::emit) { lineCount -> lineCount > 0 }

        assertEquals(FollowEnd.Stopped(2, emptyList()), end)
        assertEquals(2, reader.readCount)
    }

    @Test
    fun `stops when the last lines of an exited app meet the stop condition`() {
        val last = sampleLine("Saved")
        val reader = ScriptedReader(ArrayDeque(listOf(LogRead.Ended(listOf(last), listOf("SampleAppKt exited.")))))

        val end = follower(reader).follow(FollowPlan(null), ::emit) { lineCount -> lineCount > 0 }

        assertEquals(FollowEnd.Stopped(1, listOf("SampleAppKt exited.")), end)
    }

    @Test
    fun `never stops without a stop condition`() {
        val lines = LogRead.Lines(listOf(sampleLine("Saved")), emptyList())
        val reader = ScriptedReader(ArrayDeque(listOf(lines, lines)))

        val end = follower(reader).follow(FollowPlan(1_000L), ::emit, neverStop)

        assertEquals(FollowEnd.TimedOut(1_000L), end)
        assertEquals(listOf(lines, lines), emitted.filter { read -> read.lines.isNotEmpty() })
    }

    private fun emit(read: LogRead.Lines): Int {
        emitted += read
        return read.lines.size
    }

    private fun follower(reader: LogReader): LogFollower =
        LogFollower(reader, clock = { nowMs }) { millis ->
            pauses += millis
            nowMs += millis
        }
}
