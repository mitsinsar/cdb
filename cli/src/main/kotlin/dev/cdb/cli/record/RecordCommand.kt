package dev.cdb.cli.record

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.path
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CliText
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.MILLIS_PER_SECOND
import dev.cdb.cli.ScreenshotText
import dev.cdb.cli.duration.durationOption
import dev.cdb.cli.monotonicMillis
import dev.cdb.cli.onShutdown
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.json.toJsonText
import dev.cdb.protocol.response.CaptureMethod
import java.io.IOException
import java.nio.file.Path
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private const val RECORD_HOOK_THREAD = "cdb-record-finish"

internal data class RecordSetup(
    val runner: CommandRunner,
    val clock: () -> Long,
    val pause: (Long) -> Unit,
    val isTerminal: Boolean,
    val onShutdown: (() -> Unit) -> AutoCloseable,
    val finishWaitMs: Long,
)

internal class RecordCommand(
    private val setup: RecordSetup,
) : AppCommand(name = "record") {
    private val gif by option(RecordFlagNames.OUTPUT, RecordFlagNames.OUTPUT_LONG, help = RecordText.OUTPUT_HELP).path()
    private val frames by option(RecordFlagNames.FRAMES, help = RecordText.FRAMES_HELP).path()
    private val window by windowOption(RecordText.WINDOW_HELP)
    private val fps by option(RecordFlagNames.FPS, help = RecordText.fpsHelp(RECORD_DEFAULT_FPS, RECORD_MAX_FPS))
        .int()
        .default(RECORD_DEFAULT_FPS)
    private val timeoutMs by durationOption(
        RecordFlagNames.TIMEOUT,
        RecordText.timeoutHelp(RECORD_DEFAULT_TIMEOUT_MS, RECORD_MAX_TIMEOUT_MS),
        RECORD_DEFAULT_TIMEOUT_MS,
    )

    override fun help(context: Context): String = RecordText.HELP

    override fun helpEpilog(context: Context): String = RecordText.EXAMPLE

    override fun run() {
        val settings =
            when (val choice = chooseRecord(RecordFlagValues(gif, frames, window, fps, timeoutMs))) {
                is RecordChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
                is RecordChoice.Chosen -> choice.settings
            }
        val stop = StopSignal()
        val finished = CountDownLatch(1)
        val sink = sinkFor(settings.output)
        val hook = setup.onShutdown { stopAndAwaitFinish(stop, finished, sink) }
        try {
            record(settings, stop, sink)
        } finally {
            finished.countDown()
            hook.close()
        }
    }

    private fun stopAndAwaitFinish(
        stop: StopSignal,
        finished: CountDownLatch,
        sink: FrameSink,
    ) {
        stop.request()
        val isFinished = finished.await(setup.finishWaitMs, TimeUnit.MILLISECONDS)
        if (!isFinished) sink.abandon()
    }

    private fun record(
        settings: RecordSettings,
        stop: StopSignal,
        sink: FrameSink,
    ) {
        val screenshots = ScreenshotFrameSource(setup.runner, options.app, settings.window)
        val started = FrameNotice(screenshots, { true }) { noteStart(settings, screenshots) }
        val source = FrameNotice(started, ::isScreenCapture) { echo(ScreenshotText.SCREEN_CAPTURED, err = true) }
        val loop = RecordLoop(source, sink, LoopControl(setup.clock, setup.pause, stop))
        val summary =
            when (val outcome = loop.record(LoopSettings(MILLIS_PER_SECOND / settings.fps, settings.timeoutMs))) {
                is LoopOutcome.Failed -> exitWith(outcome.failure)
                is LoopOutcome.Recorded -> outcome.summary
            }
        val recorded = Recorded(finishedOrExit(sink), settings.output, summary, sink.frameWidth, sink.frameHeight)
        echo(if (options.json) recordedJson(recorded).toJsonText() else recordedText(recorded))
        stopNoteOf(settings, screenshots, summary)?.let { note -> echo(note, err = true) }
        reportFailedFrames(recorded)
    }

    private fun noteStart(
        settings: RecordSettings,
        screenshots: ScreenshotFrameSource,
    ) {
        val app = screenshots.recordedApp ?: return
        if (setup.isTerminal) echo(RecordText.started(settings, app.name), err = true)
    }

    private fun reportFailedFrames(recorded: Recorded) {
        val failures = recorded.summary.failures
        if (failures.count == 0) return
        if (recorded.summary.isEveryLaterFrameFailed) {
            exitWith(CommandFailure(ExitCode.CHECK_FAILED, RecordText.everyLaterFrameFailed(recorded.path, failures)))
        }
        echo(RecordText.framesFailed(failures), err = true)
    }

    private fun finishedOrExit(sink: FrameSink): Path =
        try {
            sink.finish()
        } catch (error: IOException) {
            exitWith(unwritableRecording(sink.path, error))
        }
}

private fun isScreenCapture(frame: FrameRead.Frame): Boolean = frame.method == CaptureMethod.SCREEN_CAPTURE

private fun sinkFor(output: RecordOutput): FrameSink =
    when (output) {
        is RecordOutput.Gif -> GifSink(output.path)
        is RecordOutput.Frames -> FrameFolderSink(output.folder)
    }

private fun stopNoteOf(
    settings: RecordSettings,
    screenshots: ScreenshotFrameSource,
    summary: RecordSummary,
): String? {
    val app = screenshots.recordedApp ?: return null
    return when (summary.stoppedBy) {
        StopReason.WINDOW_GONE -> RecordText.windowClosed(settings.window, app.name, summary.durationMs)
        StopReason.APP_GONE -> RecordText.appStopped(CliText.appLabel(app.name, app.pid), summary.durationMs)
        StopReason.TIMEOUT, StopReason.SIGNAL -> null
    }
}

internal fun systemRecordSetup(
    runner: CommandRunner,
    isTerminal: Boolean,
): RecordSetup =
    RecordSetup(
        runner = runner,
        clock = ::monotonicMillis,
        pause = Thread::sleep,
        isTerminal = isTerminal,
        onShutdown = { action -> onShutdown(RECORD_HOOK_THREAD, action) },
        finishWaitMs = RECORD_FINISH_WAIT_MS,
    )
