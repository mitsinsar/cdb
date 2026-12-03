package com.mitsinsar.cdb.cli.screenshot.element

import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.screenshot.ShotReport
import com.mitsinsar.cdb.cli.screenshot.screenCaptureNotes
import com.mitsinsar.cdb.cli.screenshot.screenshotJson
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.tree.UiNodeCodec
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
    val crop = cropped.picture.crop
    val cropSize = mapOf("width" to jsonNumber(crop.width.toLong()), "height" to jsonNumber(crop.height.toLong()))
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
