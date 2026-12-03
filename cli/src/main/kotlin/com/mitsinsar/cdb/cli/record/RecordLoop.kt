package com.mitsinsar.cdb.cli.record

import com.mitsinsar.cdb.cli.CommandFailure
import java.io.IOException
import kotlin.math.min

internal data class LoopSettings(
    val intervalMs: Long,
    val timeoutMs: Long,
)

internal data class LoopControl(
    val clock: () -> Long,
    val pause: (Long) -> Unit,
    val stop: StopSignal,
)

internal sealed interface LoopOutcome {
    data class Recorded(
        val summary: RecordSummary,
    ) : LoopOutcome

    data class Failed(
        val failure: CommandFailure,
    ) : LoopOutcome
}

private class PendingFrame(
    val frame: FrameRead.Frame,
    val capturedAtMs: Long,
)

private data class LoopState(
    val pending: PendingFrame,
    val requestedAtMs: Long,
    val writtenCount: Int,
    val laterFrameCount: Int = 0,
    val failures: FailedFrames = FailedFrames.NONE,
)

private sealed interface LoopStep {
    data class Continue(
        val state: LoopState,
    ) : LoopStep

    data class Stopped(
        val state: LoopState,
        val reason: StopReason,
    ) : LoopStep
}

private data class LoopRun(
    val startMs: Long,
    val settings: LoopSettings,
    val scale: Double,
)

internal class RecordLoop(
    private val source: FrameSource,
    private val sink: FrameSink,
    private val control: LoopControl,
) {
    fun record(settings: LoopSettings): LoopOutcome {
        val startMs = control.clock()
        val first =
            when (val read = source.next()) {
                is FrameRead.Frame -> read
                is FrameRead.WindowGone -> return LoopOutcome.Failed(read.failure)
                is FrameRead.AppGone -> return LoopOutcome.Failed(read.failure)
                is FrameRead.Failed -> return LoopOutcome.Failed(read.failure)
            }
        val run = LoopRun(startMs, settings, first.scale)
        return try {
            LoopOutcome.Recorded(recordFrom(LoopState(PendingFrame(first, startMs), startMs, 0), run))
        } catch (error: IOException) {
            LoopOutcome.Failed(unwritableRecording(sink.path, error))
        }
    }

    private tailrec fun recordFrom(
        state: LoopState,
        run: LoopRun,
    ): RecordSummary =
        when (val step = advanced(state, run)) {
            is LoopStep.Continue -> recordFrom(step.state, run)
            is LoopStep.Stopped -> finished(step, run)
        }

    private fun advanced(
        state: LoopState,
        run: LoopRun,
    ): LoopStep {
        stopReasonAt(run)?.let { reason -> return LoopStep.Stopped(state, reason) }
        pauseBeforeNext(state.requestedAtMs, run)
        stopReasonAt(run)?.let { reason -> return LoopStep.Stopped(state, reason) }
        val requestedAtMs = control.clock()
        return when (val read = source.next()) {
            is FrameRead.Frame -> LoopStep.Continue(withFrame(state, read, requestedAtMs))
            is FrameRead.WindowGone -> LoopStep.Stopped(state, StopReason.WINDOW_GONE)
            is FrameRead.AppGone -> LoopStep.Stopped(state, StopReason.APP_GONE)
            is FrameRead.Failed -> LoopStep.Continue(withFailure(state, read.failure, requestedAtMs))
        }
    }

    private fun withFrame(
        state: LoopState,
        frame: FrameRead.Frame,
        capturedAtMs: Long,
    ): LoopState {
        val counted = state.copy(requestedAtMs = capturedAtMs, laterFrameCount = state.laterFrameCount + 1)
        if (frame.png.contentEquals(state.pending.frame.png)) return counted
        writeFrame(state.pending, capturedAtMs)
        return counted.copy(pending = PendingFrame(frame, capturedAtMs), writtenCount = state.writtenCount + 1)
    }

    private fun withFailure(
        state: LoopState,
        failure: CommandFailure,
        requestedAtMs: Long,
    ): LoopState = state.copy(requestedAtMs = requestedAtMs, failures = state.failures.plus(failure))

    private fun finished(
        stopped: LoopStep.Stopped,
        run: LoopRun,
    ): RecordSummary {
        val stopMs = control.clock()
        writeFrame(stopped.state.pending, stopMs)
        val state = stopped.state
        return RecordSummary(
            frames = state.writtenCount + 1,
            durationMs = stopMs - run.startMs,
            stoppedBy = stopped.reason,
            scale = run.scale,
            failures = state.failures,
            isEveryLaterFrameFailed = state.failures.count > 0 && state.laterFrameCount == 0,
        )
    }

    private fun writeFrame(
        pending: PendingFrame,
        endMs: Long,
    ) {
        sink.write(KeptFrame(pending.frame.png, pending.frame.scale, endMs - pending.capturedAtMs))
    }

    private fun stopReasonAt(run: LoopRun): StopReason? {
        if (control.stop.isRequested) return StopReason.SIGNAL
        if (control.clock() - run.startMs >= run.settings.timeoutMs) return StopReason.TIMEOUT
        return null
    }

    private fun pauseBeforeNext(
        requestedAtMs: Long,
        run: LoopRun,
    ) {
        val nowMs = control.clock()
        val untilNextMs = run.settings.intervalMs - (nowMs - requestedAtMs)
        val untilTimeoutMs = run.startMs + run.settings.timeoutMs - nowMs
        val pauseMs = min(untilNextMs, untilTimeoutMs)
        if (pauseMs > 0) control.pause(pauseMs)
    }
}
