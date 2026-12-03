package com.mitsinsar.cdb.cli.inspect

import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunOutcome
import com.mitsinsar.cdb.cli.ScreenshotText
import com.mitsinsar.cdb.cli.TypedOutcome
import com.mitsinsar.cdb.cli.isMissingWindow
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.cli.typedOutcomeOfSuccess
import com.mitsinsar.cdb.inspector.Capture
import com.mitsinsar.cdb.inspector.SnapshotSource
import com.mitsinsar.cdb.inspector.WindowListing
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult

internal class RunnerSnapshotSource(
    private val runner: CommandRunner,
    private val appQuery: String,
) : SnapshotSource {
    override fun capture(window: WindowSelector?): Capture =
        when (val outcome = runner.run(appQuery, Command.Screenshot(window, withTree = true))) {
            is RunOutcome.Failed -> failedCapture(outcome)
            is RunOutcome.Succeeded -> takenCapture(typedOutcomeOfSuccess(outcome))
        }

    override fun windows(): WindowListing =
        when (val outcome = typedOutcomeOf<CommandResult.WindowList>(runner.run(appQuery, Command.ListWindows))) {
            is TypedOutcome.Failed -> WindowListing.Unavailable(outcome.failure.message)
            is TypedOutcome.Answered -> WindowListing.Listed(outcome.answer.result.windows)
        }
}

private fun failedCapture(outcome: RunOutcome.Failed): Capture {
    if (isMissingWindow(outcome)) return Capture.NoWindow(outcome.failure.message)
    return Capture.Failed(outcome.failure.message)
}

private fun takenCapture(outcome: TypedOutcome<CommandResult.ScreenshotResult>): Capture =
    when (outcome) {
        is TypedOutcome.Failed -> Capture.Failed(outcome.failure.message)
        is TypedOutcome.Answered -> takenFrom(outcome.answer)
    }

private fun takenFrom(answer: AppAnswer<CommandResult.ScreenshotResult>): Capture =
    Capture.Taken(CliText.appLabel(answer.app.name, answer.app.pid), answer.result, notesOf(answer.result))

private fun notesOf(screenshot: CommandResult.ScreenshotResult): List<String> =
    listOfNotNull(
        InspectText.PARTIAL_TREE.takeUnless { screenshot.isTreeComplete },
        ScreenshotText.SCREEN_CAPTURED.takeIf { screenshot.method == CaptureMethod.SCREEN_CAPTURE },
    )
