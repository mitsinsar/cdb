package dev.cdb.cli.record

import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.RunOutcome
import dev.cdb.cli.TypedOutcome
import dev.cdb.cli.screenshot.decodePng
import dev.cdb.cli.screenshot.invalidImage
import dev.cdb.cli.typedOutcomeOfSuccess
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CaptureMethod
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.MissingSubject

internal sealed interface FrameRead {
    class Frame(
        val png: ByteArray,
        val scale: Double,
        val method: CaptureMethod,
    ) : FrameRead

    data class WindowGone(
        val failure: CommandFailure,
    ) : FrameRead

    data class AppGone(
        val failure: CommandFailure,
    ) : FrameRead

    data class Failed(
        val failure: CommandFailure,
    ) : FrameRead
}

internal fun interface FrameSource {
    fun next(): FrameRead
}

internal class ScreenshotFrameSource(
    private val runner: CommandRunner,
    private val app: String?,
    private val window: WindowSelector?,
) : FrameSource {
    var recordedApp: PortFile? = null
        private set

    // Later frames ask by the pid of the first frame's app, so an app started mid-recording cannot make it ambiguous.
    override fun next(): FrameRead {
        val appQuery = recordedApp?.pid?.toString() ?: app
        val outcome = runner.run(appQuery, Command.Screenshot(window))
        if (outcome is RunOutcome.Succeeded) recordedApp = outcome.app
        return frameReadOf(outcome)
    }
}

private fun frameReadOf(outcome: RunOutcome): FrameRead =
    when (outcome) {
        is RunOutcome.Failed -> missOf(outcome)
        is RunOutcome.Succeeded -> frameOf(typedOutcomeOfSuccess<CommandResult.ScreenshotResult>(outcome))
    }

private fun frameOf(outcome: TypedOutcome<CommandResult.ScreenshotResult>): FrameRead =
    when (outcome) {
        is TypedOutcome.Failed -> FrameRead.Failed(outcome.failure)
        is TypedOutcome.Answered -> decodedFrame(outcome.answer)
    }

private fun decodedFrame(answer: AppAnswer<CommandResult.ScreenshotResult>): FrameRead {
    val png = decodePng(answer.result.pngBase64) ?: return FrameRead.Failed(invalidImage(answer.app))
    return FrameRead.Frame(png, answer.result.scale, answer.result.method)
}

private fun missOf(outcome: RunOutcome.Failed): FrameRead {
    val error = outcome.refusal?.error
    if (error is AgentError.NotFound &&
        error.subject == MissingSubject.WINDOW
    ) {
        return FrameRead.WindowGone(outcome.failure)
    }
    if (outcome.failure.exitCode == ExitCode.NO_APP) return FrameRead.AppGone(outcome.failure)
    return FrameRead.Failed(outcome.failure)
}
