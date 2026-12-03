package com.mitsinsar.cdb.agent.logs

import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.LogSource
import java.time.Instant

internal const val LOG_CAPTURE_LEASE_MS = 300_000L

internal data class CaptureSlots(
    val out: StreamSlot,
    val err: StreamSlot,
    val rootHandlers: () -> RootHandlers,
    val defaultHandler: DefaultHandlerSlot,
)

internal data class CaptureSetup(
    val slots: CaptureSlots,
    val newTimer: () -> LeaseTimer,
    val leaseMs: Long,
    val clock: () -> Instant,
)

private class ArmedCapture(
    val parts: CaptureParts,
    val timer: LeaseTimer,
)

private data class ArmedRead(
    val capture: ArmedCapture,
    val isNewCapture: Boolean,
)

internal class LogCapture(
    private val setup: CaptureSetup,
) {
    private var armed: ArmedCapture? = null
    private var leaseNumber = 0L

    fun read(
        after: Long,
        limit: Int,
    ): CommandResult.LogBatch {
        val armedRead = armForRead()
        val parts = armedRead.capture.parts
        val bufferRead = parts.buffer.after(after, limit)
        return CommandResult.LogBatch(
            entries = bufferRead.entries,
            hasMore = bufferRead.hasMore,
            captureStartedAt = parts.startedAt.toString(),
            isNewCapture = armedRead.isNewCapture,
        )
    }

    @Synchronized
    private fun armForRead(): ArmedRead {
        val current = armed
        val capture = current ?: arm()
        armed = capture
        runCatching { renewLease(capture.timer) }
            .onFailure { failure -> undoAfterFailure({ endLease(leaseNumber) }, failure) }
            .getOrThrow()
        return ArmedRead(capture, isNewCapture = current == null)
    }

    private fun renewLease(timer: LeaseTimer) {
        leaseNumber++
        val lease = leaseNumber
        timer.cancel()
        timer.schedule(setup.leaseMs) { endLease(lease) }
    }

    @Synchronized
    private fun endLease(lease: Long) {
        if (lease != leaseNumber) return
        val capture = armed ?: return
        armed = null
        try {
            capture.parts.removeAll()
        } finally {
            capture.timer.shutdown()
        }
    }

    private fun arm(): ArmedCapture {
        val parts = CaptureParts(LogBuffer(), setup.clock())
        return runCatching { installAll(parts) }
            .onFailure { failure -> undoAfterFailure(parts::removeAll, failure) }
            .getOrThrow()
    }

    private fun installAll(parts: CaptureParts): ArmedCapture {
        val isJulArmed = installJul(parts)
        installUncaught(parts)
        val skip = streamSkipFilter(isJulArmed)
        installTee(parts, setup.slots.out, LineRecording(LogSource.STDOUT, parts.buffer::append, skip))
        installTee(parts, setup.slots.err, LineRecording(LogSource.STDERR, parts.buffer::append, skip))
        return ArmedCapture(parts, setup.newTimer())
    }

    private fun installJul(parts: CaptureParts): Boolean =
        try {
            parts.installed(installJulCapture(setup.slots.rootHandlers(), parts.buffer::append))
            true
        } catch (ignoredMissingLogging: LinkageError) {
            false
        } catch (ignoredLoggingFailure: Exception) {
            false
        }

    private fun installUncaught(parts: CaptureParts) {
        val slot = setup.slots.defaultHandler
        val previous = slot.get()
        val capture = UncaughtCapture(previous, parts.buffer::append, setup.slots.err::get)
        slot.set(capture)
        parts.installed {
            if (slot.get() === capture) slot.set(previous)
            capture.stopRecording()
        }
    }

    private fun installTee(
        parts: CaptureParts,
        slot: StreamSlot,
        recording: LineRecording,
    ) {
        val original = slot.get()
        val tee = StreamTee(original, recording)
        slot.set(tee.stream)
        parts.installed {
            if (slot.get() === tee.stream) slot.set(original)
            tee.stopRecording()
        }
    }

    private fun undoAfterFailure(
        undo: () -> Unit,
        failure: Throwable,
    ) {
        runCatching(undo).onFailure(failure::addSuppressed)
    }
}

private fun streamSkipFilter(isJulArmed: Boolean): LineFilter {
    if (!isJulArmed) return UncaughtPrinting
    return LineFilter { UncaughtPrinting.isSkipped() || JulWriterCheck.isSkipped() }
}
