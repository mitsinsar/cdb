package dev.cdb.cli.mcp

import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ScreenshotText
import dev.cdb.cli.marks.MarkListPrinter
import dev.cdb.cli.marks.MarkStore
import dev.cdb.cli.screenshot.MarkedShot
import dev.cdb.cli.screenshot.decodePng
import dev.cdb.cli.screenshot.invalidImage
import dev.cdb.cli.screenshot.markScreenshot
import dev.cdb.cli.screenshot.numberedScreenshotJson
import dev.cdb.cli.screenshot.saveMarks
import dev.cdb.cli.screenshot.screenshotJson
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.ScreenshotRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CaptureMethod
import dev.cdb.protocol.response.CommandResult
import java.util.Base64

internal fun takeScreenshot(
    request: ScreenshotRequest,
    runner: CommandRunner,
    marks: MarkStore,
): ToolAnswer {
    val command = Command.Screenshot(windowOf(request.window), withTree = request.marks)
    val outcome = typedOutcomeOf<CommandResult.ScreenshotResult>(runner.run(request.app, command))
    if (request.marks) return outcome.toAnswer { answer -> numberedScreenshotAnswer(answer, marks) }
    return outcome.toAnswer(::screenshotAnswer)
}

private fun screenshotAnswer(answer: AppAnswer<CommandResult.ScreenshotResult>): ToolAnswer {
    val result = answer.result
    if (decodePng(result.pngBase64) == null) return failedWith(invalidImage(answer.app))
    val text = withWarnings(capturedText(result), screenCaptureWarnings(result))
    return ToolAnswer.Succeeded(text, screenshotJson(result), images = listOf(result.pngBase64))
}

private fun numberedScreenshotAnswer(
    answer: AppAnswer<CommandResult.ScreenshotResult>,
    marks: MarkStore,
): ToolAnswer {
    val shot =
        when (val marked = markScreenshot(answer.app, answer.result)) {
            is MarkedShot.Failed -> return failedWith(marked.failure)
            is MarkedShot.Drawn -> marked
        }
    val saveNote = saveMarks(answer.app, shot.numbered, marks)
    val nodes = shot.numbered.choice.nodes
    val lead = "${capturedText(answer.result)} ${McpMarkText.numberedLead(nodes.size)}"
    val warnings = screenCaptureWarnings(answer.result) + shot.notes + listOfNotNull(saveNote)
    val text = withWarnings((listOf(lead) + MarkListPrinter.lines(nodes)).joinToString(LINE_BREAK), warnings)
    val json = numberedScreenshotJson(answer.result, shot.numbered)
    return ToolAnswer.Succeeded(text, json, images = listOf(Base64.getEncoder().encodeToString(shot.png)))
}

private fun capturedText(result: CommandResult.ScreenshotResult): String =
    ScreenshotText.captured(result.width, result.height, result.scale)

private fun screenCaptureWarnings(result: CommandResult.ScreenshotResult): List<String> =
    listOfNotNull(ScreenshotText.SCREEN_CAPTURED.takeIf { result.method == CaptureMethod.SCREEN_CAPTURE })
