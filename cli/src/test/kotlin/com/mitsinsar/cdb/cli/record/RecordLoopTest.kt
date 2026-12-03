package com.mitsinsar.cdb.cli.record

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.IOException
import java.nio.file.Path

private const val REQUEST_MS = 10L
private val windowMiss = CommandFailure(ExitCode.CHECK_FAILED, "No window 0.")
private val settings = LoopSettings(intervalMs = 100, timeoutMs = 1_000)

class RecordLoopTest {
    private var nowMs = 0L
    private val stop = StopSignal()
    private val sink = RecordingSink()

    @Test
    fun `takes frames at the interval`() {
        val outcome = record(distinctFrames())

        val summary = (outcome as LoopOutcome.Recorded).summary
        assertEquals(10, summary.frames)
        assertEquals(List(10) { 100L }, sink.durations())
    }

    @Test
    fun `takes the next frame at once after a slow one`() {
        var count = 0
        val source =
            FrameSource {
                count += 1
                nowMs += if (count == 2) 250 else REQUEST_MS
                frameNumbered(count)
            }

        record(source)

        assertEquals(listOf(100L, 250L), sink.durations().take(2))
    }

    @Test
    fun `merges identical frames into a longer one`() {
        var count = 0
        val source =
            FrameSource {
                count += 1
                nowMs += REQUEST_MS
                frameNumbered(if (count <= 3) 1 else count)
            }

        record(source)

        assertEquals(300L, sink.durations().first())
    }

    @Test
    fun `stops at the timeout and writes the last frame`() {
        val outcome = record(distinctFrames())

        val summary = (outcome as LoopOutcome.Recorded).summary
        assertEquals(StopReason.TIMEOUT, summary.stoppedBy)
        assertEquals(1_000L, summary.durationMs)
        assertEquals(100L, sink.durations().last())
    }

    @Test
    fun `stops when asked`() {
        var count = 0
        val source =
            FrameSource {
                count += 1
                nowMs += REQUEST_MS
                if (count == 3) stop.request()
                frameNumbered(count)
            }

        val outcome = record(source)

        assertEquals(StopReason.SIGNAL, (outcome as LoopOutcome.Recorded).summary.stoppedBy)
        assertEquals(3, sink.durations().size)
    }

    @Test
    fun `stops when the window closes and keeps what it has`() {
        val outcome = record(framesThen(FrameRead.WindowGone(windowMiss)))

        val summary = (outcome as LoopOutcome.Recorded).summary
        assertEquals(StopReason.WINDOW_GONE, summary.stoppedBy)
        assertEquals(2, summary.frames)
    }

    @Test
    fun `stops when the app goes away and keeps what it has`() {
        val gone = FrameRead.AppGone(CommandFailure(ExitCode.NO_APP, "Notes stopped."))

        val outcome = record(framesThen(gone))

        val summary = (outcome as LoopOutcome.Recorded).summary
        assertEquals(StopReason.APP_GONE, summary.stoppedBy)
        assertEquals(2, sink.durations().size)
    }

    @Test
    fun `counts screenshots that failed mid-recording`() {
        val busy = CommandFailure(ExitCode.CHECK_FAILED, "Notes is busy.")

        val outcome = record(framesFailingAt(setOf(2, 3), busy))

        val summary = (outcome as LoopOutcome.Recorded).summary
        assertEquals(FailedFrames(2, busy), summary.failures)
        assertEquals(false, summary.isEveryLaterFrameFailed)
        assertEquals(300L, sink.durations().first())
    }

    @Test
    fun `reports when every screenshot after the first failed`() {
        val busy = CommandFailure(ExitCode.CHECK_FAILED, "Notes is busy.")

        val outcome = record(framesFailingAt((2..100).toSet(), busy))

        val summary = (outcome as LoopOutcome.Recorded).summary
        assertEquals(true, summary.isEveryLaterFrameFailed)
        assertEquals(1, summary.frames)
        assertEquals(9, summary.failures.count)
    }

    @Test
    fun `fails when the window is missing at the start`() {
        val outcome = record { FrameRead.WindowGone(windowMiss) }

        assertEquals(LoopOutcome.Failed(windowMiss), outcome)
        assertEquals(emptyList<Long>(), sink.durations())
    }

    @Test
    fun `fails when the recording cannot be written`() {
        sink.failure = IOException("No space left on device")

        val outcome = record(distinctFrames())

        val failure = (outcome as LoopOutcome.Failed).failure
        assertEquals(ExitCode.BAD_USAGE, failure.exitCode)
        assertEquals("Could not write the recording to /abs/demo.gif: No space left on device", failure.message)
    }

    private fun record(source: FrameSource): LoopOutcome {
        val control = LoopControl(clock = { nowMs }, pause = { pauseMs -> nowMs += pauseMs }, stop = stop)
        return RecordLoop(source, sink, control).record(settings)
    }

    private fun distinctFrames(): FrameSource {
        var count = 0
        return FrameSource {
            count += 1
            nowMs += REQUEST_MS
            frameNumbered(count)
        }
    }

    private fun framesThen(last: FrameRead): FrameSource {
        var count = 0
        return FrameSource {
            count += 1
            nowMs += REQUEST_MS
            if (count <= 2) frameNumbered(count) else last
        }
    }

    private fun framesFailingAt(
        failing: Set<Int>,
        failure: CommandFailure,
    ): FrameSource {
        var count = 0
        return FrameSource {
            count += 1
            nowMs += REQUEST_MS
            if (count in failing) FrameRead.Failed(failure) else frameNumbered(count)
        }
    }

    private fun frameNumbered(number: Int): FrameRead =
        FrameRead.Frame(byteArrayOf(number.toByte()), 2.0, CaptureMethod.SKIKO_SNAPSHOT)
}

private class RecordingSink : FrameSink {
    private val written = mutableListOf<KeptFrame>()
    var failure: IOException? = null

    override val path: Path = Path.of("/abs/demo.gif")
    override val frameWidth: Int = 0
    override val frameHeight: Int = 0

    override fun write(frame: KeptFrame) {
        failure?.let { error -> throw error }
        written.add(frame)
    }

    override fun finish(): Path = path

    override fun abandon() = Unit

    fun durations(): List<Long> = written.map(KeptFrame::durationMs)
}
