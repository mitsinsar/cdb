package dev.cdb.cli.mcp

import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.screenshot.ShotWindow
import dev.cdb.cli.screenshot.element.CroppedElement
import dev.cdb.cli.screenshot.element.ElementSave
import dev.cdb.cli.screenshot.element.ElementShotOutcome
import dev.cdb.cli.screenshot.element.ElementShotRequest
import dev.cdb.cli.screenshot.element.ElementShotText
import dev.cdb.cli.screenshot.element.elementShotJson
import dev.cdb.cli.screenshot.element.saveElementShot
import dev.cdb.cli.screenshot.element.takeElementShot
import dev.cdb.cli.screenshot.screenCaptureNotes
import dev.cdb.mcp.tools.cdb.ScreenshotRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import java.nio.file.Path

internal fun elementAnswer(
    request: ScreenshotRequest,
    target: TargetDraft,
    shooter: Shooter,
): ToolAnswer {
    val outcome = takeElementShot(elementRequestOf(request, target), shooter.runner, shooter.marks)
    val output = outputOf(request)
    if (output == null) return unsavedAnswer(outcome)
    return when (val saved = saveElementShot(outcome, output)) {
        is ElementSave.Failed -> failedWith(saved.failure)
        is ElementSave.Saved -> croppedAnswer(saved.cropped, saved.path)
    }
}

private fun elementRequestOf(
    request: ScreenshotRequest,
    target: TargetDraft,
): ElementShotRequest =
    ElementShotRequest(ShotWindow(request.app, windowOf(request.window)), target, MCP_PARAMETER_NAMES)

private fun unsavedAnswer(outcome: ElementShotOutcome): ToolAnswer =
    when (outcome) {
        is ElementShotOutcome.Failed -> failedWith(outcome.failure)
        is ElementShotOutcome.Cropped -> croppedAnswer(outcome.cropped, path = null)
    }

private fun croppedAnswer(
    cropped: CroppedElement,
    path: Path?,
): ToolAnswer {
    val text = withWarnings(withSavedNote(ElementShotText.captured(cropped), path), screenCaptureNotes(cropped.result))
    val json = elementShotJson(cropped, path)
    return ToolAnswer.Succeeded(text, json, images = listOf(base64Of(cropped.picture.png)))
}
