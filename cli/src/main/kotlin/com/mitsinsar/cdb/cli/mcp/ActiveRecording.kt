package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.MILLIS_PER_SECOND
import com.mitsinsar.cdb.cli.ScreenshotText
import com.mitsinsar.cdb.cli.record.FrameSink
import com.mitsinsar.cdb.cli.record.RecordSettings
import com.mitsinsar.cdb.cli.record.Recorded
import com.mitsinsar.cdb.cli.record.RecordingNotices
import com.mitsinsar.cdb.cli.record.RecordingRequest
import com.mitsinsar.cdb.cli.record.RecordingResult
import com.mitsinsar.cdb.cli.record.StopSignal
import com.mitsinsar.cdb.cli.record.everyLaterFrameFailure
import com.mitsinsar.cdb.cli.record.runRecording
import com.mitsinsar.cdb.protocol.discovery.PortFile
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

private const val RECORD_THREAD_NAME = "cdb-mcp-record"

internal class ActiveRecording(
    val settings: RecordSettings,
    val sink: FrameSink,
) {
    private val stop = StopSignal()
    private val firstFrame = CountDownLatch(1)
    private val finished = CountDownLatch(1)
    private val startedApp = AtomicReference<PortFile?>()
    private val result = AtomicReference<RecordingResult?>()
    private val isScreenCaptured = AtomicBoolean(false)
    private var thread: Thread? = null

    val isRunning: Boolean get() = finished.count > 0

    fun begin(
        request: RecordingRequest,
        newThread: (String, Runnable) -> Thread,
    ) {
        val notices = RecordingNotices(::noteStarted) { isScreenCaptured.set(true) }
        val started = newThread(RECORD_THREAD_NAME) { record(request, notices) }
        // A stop that times out leaves this thread behind with its file abandoned; it must not keep cdb mcp alive.
        started.isDaemon = true
        thread = started
        started.start()
    }

    fun awaitFirstFrame(): RecordingStart {
        firstFrame.await()
        val app = startedApp.get()
        if (app != null) return RecordingStart.Started(CliText.appLabel(app.name, app.pid), settings)
        thread?.join()
        return RecordingStart.Refused(failureOf(result.get()))
    }

    fun stopAndAwait(finishWaitMs: Long): RecordingStop {
        stop.request()
        val waitMs = finishWaitMs + MILLIS_PER_SECOND / settings.fps
        if (!finished.await(waitMs, TimeUnit.MILLISECONDS)) {
            sink.abandon()
            return RecordingStop.Failed(recordFailure(McpRecordText.unfinished(sink.path, waitMs)))
        }
        thread?.join()
        return stopOf(result.get())
    }

    private fun record(
        request: RecordingRequest,
        notices: RecordingNotices,
    ) {
        try {
            result.set(runRecording(request, stop, notices))
        } finally {
            if (result.get() == null) sink.abandon()
            finished.countDown()
            firstFrame.countDown()
        }
    }

    private fun noteStarted(app: PortFile) {
        startedApp.set(app)
        firstFrame.countDown()
    }

    private fun stopOf(outcome: RecordingResult?): RecordingStop =
        when (outcome) {
            is RecordingResult.Recorded -> RecordingStop.Finished(outcome.recorded, notesOf(outcome))
            is RecordingResult.Failed, null -> RecordingStop.Failed(failureOf(outcome))
        }

    private fun notesOf(outcome: RecordingResult.Recorded): List<String> =
        listOfNotNull(ScreenshotText.SCREEN_CAPTURED.takeIf { isScreenCaptured.get() }) +
            outcome.notes +
            listOfNotNull(everyLaterFrameFailure(outcome.recorded)?.message)
}

private fun failureOf(outcome: RecordingResult?): CommandFailure =
    (outcome as? RecordingResult.Failed)?.failure ?: recordFailure(McpRecordText.STOPPED_UNEXPECTEDLY)

private fun recordFailure(message: String): CommandFailure = CommandFailure(ExitCode.CHECK_FAILED, message)
