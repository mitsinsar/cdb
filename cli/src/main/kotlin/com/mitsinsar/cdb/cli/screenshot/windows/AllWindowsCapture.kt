package com.mitsinsar.cdb.cli.screenshot.windows

import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.RunOutcome
import com.mitsinsar.cdb.cli.TypedOutcome
import com.mitsinsar.cdb.cli.isMissingWindow
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.cli.screenshot.decodePng
import com.mitsinsar.cdb.cli.screenshot.invalidImage
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.cli.typedOutcomeOfSuccess
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowState

internal class WindowShot(
    val window: WindowInfo,
    val result: CommandResult.ScreenshotResult,
    val png: ByteArray,
)

internal sealed interface AllWindowsCapture {
    class Captured(
        val shots: List<WindowShot>,
        val notes: List<String>,
    ) : AllWindowsCapture

    data class Failed(
        val failure: CommandFailure,
    ) : AllWindowsCapture
}

internal fun captureAllWindows(
    appQuery: String?,
    runner: CommandRunner,
): AllWindowsCapture =
    when (val listed = typedOutcomeOf<CommandResult.WindowList>(runner.runIfSupported(appQuery, Command.ListWindows))) {
        is TypedOutcome.Failed -> AllWindowsCapture.Failed(listed.failure)
        is TypedOutcome.Answered -> captureListed(listed.answer, runner)
    }

private sealed interface WindowCapture {
    class Taken(
        val shot: WindowShot,
    ) : WindowCapture

    data class Skipped(
        val note: String,
    ) : WindowCapture

    data class Failed(
        val failure: CommandFailure,
    ) : WindowCapture
}

private fun captureListed(
    listed: AppAnswer<CommandResult.WindowList>,
    runner: CommandRunner,
): AllWindowsCapture {
    val windows = listed.result.windows.sortedBy { window -> window.index }
    val captures = mutableListOf<WindowCapture>()
    for (window in windows) {
        val capture = captureOne(listed.app, window, runner)
        if (capture is WindowCapture.Failed) return AllWindowsCapture.Failed(capture.failure)
        captures += capture
    }
    return capturedOrNothing(listed.app, captures)
}

private fun capturedOrNothing(
    app: PortFile,
    captures: List<WindowCapture>,
): AllWindowsCapture {
    val shots = captures.filterIsInstance<WindowCapture.Taken>().map { taken -> taken.shot }
    if (shots.isEmpty()) return AllWindowsCapture.Failed(nothingCaptured(app))
    val notes = captures.filterIsInstance<WindowCapture.Skipped>().map { skipped -> skipped.note }
    return AllWindowsCapture.Captured(shots, notes)
}

private fun captureOne(
    app: PortFile,
    window: WindowInfo,
    runner: CommandRunner,
): WindowCapture {
    if (WindowState.MINIMISED in window.states) return WindowCapture.Skipped(AllWindowsText.minimised(window))
    return when (val outcome = runner.runIfSupportedOn(app, Command.Screenshot(WindowSelector.ByIndex(window.index)))) {
        is RunOutcome.Failed -> failedCapture(outcome, window)
        is RunOutcome.Succeeded -> takenCapture(typedOutcomeOfSuccess(outcome), window)
    }
}

private fun failedCapture(
    outcome: RunOutcome.Failed,
    window: WindowInfo,
): WindowCapture {
    if (isMissingWindow(outcome)) return WindowCapture.Skipped(AllWindowsText.closed(window))
    return WindowCapture.Failed(outcome.failure)
}

private fun takenCapture(
    outcome: TypedOutcome<CommandResult.ScreenshotResult>,
    window: WindowInfo,
): WindowCapture {
    val answer =
        when (outcome) {
            is TypedOutcome.Failed -> return WindowCapture.Failed(outcome.failure)
            is TypedOutcome.Answered -> outcome.answer
        }
    val png = decodePng(answer.result.pngBase64) ?: return WindowCapture.Failed(invalidImage(answer.app))
    return WindowCapture.Taken(WindowShot(window, answer.result, png))
}

private fun nothingCaptured(app: PortFile): CommandFailure =
    CommandFailure(ExitCode.CHECK_FAILED, AllWindowsText.nothingCaptured(labelOf(app)))
