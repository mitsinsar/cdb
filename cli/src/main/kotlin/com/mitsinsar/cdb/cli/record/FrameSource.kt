package com.mitsinsar.cdb.cli.record

import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.RunOutcome
import com.mitsinsar.cdb.cli.TypedOutcome
import com.mitsinsar.cdb.cli.isMissingWindow
import com.mitsinsar.cdb.cli.screenshot.decodePng
import com.mitsinsar.cdb.cli.screenshot.invalidImage
import com.mitsinsar.cdb.cli.typedOutcomeOfSuccess
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult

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
    if (isMissingWindow(outcome)) return FrameRead.WindowGone(outcome.failure)
    if (outcome.failure.exitCode == ExitCode.NO_APP) return FrameRead.AppGone(outcome.failure)
    return FrameRead.Failed(outcome.failure)
}
