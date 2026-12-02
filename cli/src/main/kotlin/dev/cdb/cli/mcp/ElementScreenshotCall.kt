package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.marks.MarkStore
import dev.cdb.cli.screenshot.element.CroppedElement
import dev.cdb.cli.screenshot.element.ElementShotOutcome
import dev.cdb.cli.screenshot.element.ElementShotRequest
import dev.cdb.cli.screenshot.element.ElementShotText
import dev.cdb.cli.screenshot.element.elementShotJson
import dev.cdb.cli.screenshot.element.takeElementShot
import dev.cdb.cli.screenshot.screenCaptureNotes
import dev.cdb.mcp.tools.cdb.ToolAnswer

internal fun elementAnswer(
    request: ElementShotRequest,
    runner: CommandRunner,
    marks: MarkStore,
): ToolAnswer =
    when (val outcome = takeElementShot(request, runner, marks)) {
        is ElementShotOutcome.Failed -> failedWith(outcome.failure)
        is ElementShotOutcome.Cropped -> croppedAnswer(outcome.cropped)
    }

private fun croppedAnswer(cropped: CroppedElement): ToolAnswer {
    val text = withWarnings(ElementShotText.captured(cropped), screenCaptureNotes(cropped.result))
    val json = elementShotJson(cropped, path = null)
    return ToolAnswer.Succeeded(text, json, images = listOf(base64Of(cropped.picture.png)))
}
