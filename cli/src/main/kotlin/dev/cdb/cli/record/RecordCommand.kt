package dev.cdb.cli.record

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.path
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ScreenshotText
import dev.cdb.cli.duration.durationOption
import dev.cdb.cli.monotonicMillis
import dev.cdb.cli.onShutdown
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.json.toJsonText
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
            when (val choice = chooseRecord(RecordFlagValues(gif, frames, window, fps, timeoutMs), CLI_RECORD_NAMES)) {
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
        val tools = RecordingTools(setup.runner, setup.clock, setup.pause)
        val notices =
            RecordingNotices({ app -> noteStart(settings, app) }, { echo(ScreenshotText.SCREEN_CAPTURED, err = true) })
        val (recorded, notes) =
            when (val result = runRecording(RecordingRequest(tools, options.app, settings, sink), stop, notices)) {
                is RecordingResult.Failed -> exitWith(result.failure)
                is RecordingResult.Recorded -> result
            }
        echo(if (options.json) recordedJson(recorded).toJsonText() else recordedText(recorded))
        notes.forEach { note -> echo(note, err = true) }
        everyLaterFrameFailure(recorded)?.let { failure -> exitWith(failure) }
    }

    private fun noteStart(
        settings: RecordSettings,
        app: PortFile,
    ) {
        if (setup.isTerminal) echo(RecordText.started(settings, app.name), err = true)
    }
}

private fun sinkFor(output: RecordOutput): FrameSink =
    when (output) {
        is RecordOutput.Gif -> GifSink(output.path)
        is RecordOutput.Frames -> FrameFolderSink(output.folder)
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
