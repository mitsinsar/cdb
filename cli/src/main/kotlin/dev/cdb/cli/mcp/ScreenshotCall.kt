package dev.cdb.cli.mcp

import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ScreenshotText
import dev.cdb.cli.screenshot.decodePng
import dev.cdb.cli.screenshot.invalidImage
import dev.cdb.cli.screenshot.screenshotJson
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.ScreenshotRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CaptureMethod
import dev.cdb.protocol.response.CommandResult

internal fun takeScreenshot(
    request: ScreenshotRequest,
    runner: CommandRunner,
): ToolAnswer {
    val outcome = runner.run(request.app, Command.Screenshot(windowOf(request.window)))
    return typedOutcomeOf<CommandResult.ScreenshotResult>(outcome).toAnswer(::screenshotAnswer)
}

private fun screenshotAnswer(answer: AppAnswer<CommandResult.ScreenshotResult>): ToolAnswer {
    val result = answer.result
    if (decodePng(result.pngBase64) == null) return failedWith(invalidImage(answer.app))
    val isScreenCapture = result.method == CaptureMethod.SCREEN_CAPTURE
    val warnings = listOfNotNull(ScreenshotText.SCREEN_CAPTURED.takeIf { isScreenCapture })
    val text = withWarnings(ScreenshotText.captured(result.width, result.height, result.scale), warnings)
    return ToolAnswer.Succeeded(text, screenshotJson(result), image = result.pngBase64)
}
