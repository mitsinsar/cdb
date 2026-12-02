package dev.cdb.cli.record

import dev.cdb.cli.CliText
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.MILLIS_PER_SECOND
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.response.CaptureMethod
import java.io.IOException

internal data class RecordingTools(
    val runner: CommandRunner,
    val clock: () -> Long,
    val pause: (Long) -> Unit,
)

internal data class RecordingRequest(
    val tools: RecordingTools,
    val app: String?,
    val settings: RecordSettings,
    val sink: FrameSink,
)

internal data class RecordingNotices(
    val started: (PortFile) -> Unit,
    val screenCaptured: () -> Unit,
)

internal sealed interface RecordingResult {
    data class Recorded(
        val recorded: dev.cdb.cli.record.Recorded,
        val notes: List<String>,
    ) : RecordingResult

    data class Failed(
        val failure: CommandFailure,
    ) : RecordingResult
}

internal fun runRecording(
    request: RecordingRequest,
    stop: StopSignal,
    notices: RecordingNotices,
): RecordingResult {
    val screenshots = ScreenshotFrameSource(request.tools.runner, request.app, request.settings.window)
    val source = noticedSource(screenshots, notices)
    val loop = RecordLoop(source, request.sink, LoopControl(request.tools.clock, request.tools.pause, stop))
    val settings = request.settings
    return when (val outcome = loop.record(LoopSettings(MILLIS_PER_SECOND / settings.fps, settings.timeoutMs))) {
        is LoopOutcome.Failed -> RecordingResult.Failed(outcome.failure)
        is LoopOutcome.Recorded -> finishedRecording(request, outcome.summary, screenshots.recordedApp)
    }
}

internal fun everyLaterFrameFailure(recorded: Recorded): CommandFailure? {
    val failures = recorded.summary.failures
    if (failures.count == 0 || !recorded.summary.isEveryLaterFrameFailed) return null
    return CommandFailure(ExitCode.CHECK_FAILED, RecordText.everyLaterFrameFailed(recorded.path, failures))
}

private fun finishedRecording(
    request: RecordingRequest,
    summary: RecordSummary,
    app: PortFile?,
): RecordingResult {
    val sink = request.sink
    val path =
        try {
            sink.finish()
        } catch (error: IOException) {
            return RecordingResult.Failed(unwritableRecording(sink.path, error))
        }
    val recorded = Recorded(path, request.settings.output, summary, sink.frameWidth, sink.frameHeight)
    return RecordingResult.Recorded(recorded, notesOf(request.settings, app, summary))
}

private fun noticedSource(
    screenshots: ScreenshotFrameSource,
    notices: RecordingNotices,
): FrameSource {
    val started = FrameNotice(screenshots, { true }) { screenshots.recordedApp?.let(notices.started) }
    return FrameNotice(started, ::isScreenCapture) { notices.screenCaptured() }
}

private fun isScreenCapture(frame: FrameRead.Frame): Boolean = frame.method == CaptureMethod.SCREEN_CAPTURE

private fun notesOf(
    settings: RecordSettings,
    app: PortFile?,
    summary: RecordSummary,
): List<String> =
    listOfNotNull(
        app?.let { recordedApp ->
            stopNoteOf(settings, recordedApp, summary)
        },
        framesFailedNote(summary),
    )

private fun framesFailedNote(summary: RecordSummary): String? {
    if (summary.failures.count == 0 || summary.isEveryLaterFrameFailed) return null
    return RecordText.framesFailed(summary.failures)
}

private fun stopNoteOf(
    settings: RecordSettings,
    app: PortFile,
    summary: RecordSummary,
): String? =
    when (summary.stoppedBy) {
        StopReason.WINDOW_GONE -> RecordText.windowClosed(settings.window, app.name, summary.durationMs)
        StopReason.APP_GONE -> RecordText.appStopped(CliText.appLabel(app.name, app.pid), summary.durationMs)
        StopReason.TIMEOUT, StopReason.SIGNAL -> null
    }
