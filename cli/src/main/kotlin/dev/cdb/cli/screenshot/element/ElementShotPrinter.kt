package dev.cdb.cli.screenshot.element

import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.screenshot.ShotReport
import dev.cdb.cli.screenshot.screenCaptureNotes
import dev.cdb.cli.screenshot.screenshotJson
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.tree.UiNodeCodec
import java.nio.file.Path

internal fun elementReport(save: ElementSave): ShotReport =
    when (save) {
        is ElementSave.Failed -> ShotReport.Failed(save.failure)
        is ElementSave.Saved -> savedElementReport(save)
    }

internal fun elementShotJson(
    cropped: CroppedElement,
    path: Path?,
): JsonObject {
    val pathField = path?.let { saved -> mapOf("path" to JsonString(saved.toString())) }.orEmpty()
    val cropSize =
        mapOf(
            "width" to
                jsonNumber(
                    cropped.picture.crop.width
                        .toLong(),
                ),
            "height" to
                jsonNumber(
                    cropped.picture.crop.height
                        .toLong(),
                ),
        )
    val elementFields =
        mapOf(
            "window" to jsonNumber(cropped.element.windowIndex.toLong()),
            "element" to UiNodeCodec.encodeFlatObject(cropped.element),
        )
    return JsonObject(pathField + screenshotJson(cropped.result).fields + cropSize + elementFields)
}

private fun savedElementReport(save: ElementSave.Saved): ShotReport =
    ShotReport.Printed(
        save.path.toString(),
        elementShotJson(save.cropped, save.path),
        screenCaptureNotes(save.cropped.result),
    )
