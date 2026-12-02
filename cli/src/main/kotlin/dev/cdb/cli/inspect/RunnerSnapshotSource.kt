package dev.cdb.cli.inspect

import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CliText
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.RunOutcome
import dev.cdb.cli.ScreenshotText
import dev.cdb.cli.TypedOutcome
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.cli.typedOutcomeOfSuccess
import dev.cdb.inspector.Capture
import dev.cdb.inspector.SnapshotSource
import dev.cdb.inspector.WindowListing
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CaptureMethod
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.MissingSubject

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
    if (isMissingWindow(outcome.refusal?.error)) return Capture.NoWindow(outcome.failure.message)
    return Capture.Failed(outcome.failure.message)
}

private fun isMissingWindow(error: AgentError?): Boolean =
    error is AgentError.NotFound && error.subject == MissingSubject.WINDOW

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
