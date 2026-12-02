package dev.cdb.cli.mcp

import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.marks.MarkListPrinter
import dev.cdb.cli.screenshot.MarkedShot
import dev.cdb.cli.screenshot.decodePng
import dev.cdb.cli.screenshot.invalidImage
import dev.cdb.cli.screenshot.markScreenshot
import dev.cdb.cli.screenshot.numberedScreenshotJson
import dev.cdb.cli.screenshot.saveMarks
import dev.cdb.cli.screenshot.screenCaptureNotes
import dev.cdb.cli.screenshot.screenshotJson
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.ScreenshotRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import java.nio.file.Path

internal fun windowAnswer(
    request: ScreenshotRequest,
    runner: CommandRunner,
): ToolAnswer {
    val command = Command.Screenshot(windowOf(request.window))
    val outcome = typedOutcomeOf<CommandResult.ScreenshotResult>(runner.run(request.app, command))
    return outcome.toAnswer { answer -> screenshotAnswer(answer, outputOf(request)) }
}

internal fun numberedAnswer(
    request: ScreenshotRequest,
    shooter: Shooter,
): ToolAnswer {
    val command = Command.Screenshot(windowOf(request.window), withTree = true)
    val outcome = typedOutcomeOf<CommandResult.ScreenshotResult>(shooter.runner.run(request.app, command))
    return outcome.toAnswer { answer -> numberedScreenshotAnswer(answer, NumberedShot(outputOf(request), shooter)) }
}

private fun screenshotAnswer(
    answer: AppAnswer<CommandResult.ScreenshotResult>,
    output: Path?,
): ToolAnswer {
    val result = answer.result
    val png = decodePng(result.pngBase64) ?: return failedWith(invalidImage(answer.app))
    val text = PictureText(listOf(capturedText(result)), screenCaptureNotes(result))
    val picture = McpPicture(text, screenshotJson(result), png)
    return pictureAnswer(picture, output)
}

private data class NumberedShot(
    val output: Path?,
    val shooter: Shooter,
)

private fun numberedScreenshotAnswer(
    answer: AppAnswer<CommandResult.ScreenshotResult>,
    numberedShot: NumberedShot,
): ToolAnswer {
    val shot =
        when (val marked = markScreenshot(answer.app, answer.result)) {
            is MarkedShot.Failed -> return failedWith(marked.failure)
            is MarkedShot.Drawn -> marked
        }
    val saved = savePicture(shot.png, numberedShot.output)
    if (saved is PictureSave.Failed) return saved.answer
    val saveNote = saveMarks(answer.app, shot.numbered, numberedShot.shooter.marks)
    val nodes = shot.numbered.choice.nodes
    val lead = "${capturedText(answer.result)} ${McpMarkText.numberedLead(nodes.size)}"
    val warnings = screenCaptureNotes(answer.result) + shot.notes + listOfNotNull(saveNote)
    val json = numberedScreenshotJson(answer.result, shot.numbered)
    val text = PictureText(listOf(lead) + MarkListPrinter.lines(nodes), warnings)
    return savedPictureAnswer(McpPicture(text, json, shot.png), saved)
}
