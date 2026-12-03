package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.marks.MarkListPrinter
import com.mitsinsar.cdb.cli.screenshot.MarkedShot
import com.mitsinsar.cdb.cli.screenshot.decodePng
import com.mitsinsar.cdb.cli.screenshot.invalidImage
import com.mitsinsar.cdb.cli.screenshot.markScreenshot
import com.mitsinsar.cdb.cli.screenshot.numberedScreenshotJson
import com.mitsinsar.cdb.cli.screenshot.saveMarks
import com.mitsinsar.cdb.cli.screenshot.screenCaptureNotes
import com.mitsinsar.cdb.cli.screenshot.screenshotJson
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.mcp.tools.cdb.ScreenshotRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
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
