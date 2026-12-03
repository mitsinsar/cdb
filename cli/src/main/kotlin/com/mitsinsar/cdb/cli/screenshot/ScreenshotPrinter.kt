package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.cli.marks.MarkListPrinter
import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.response.CommandResult
import java.nio.file.Path

internal fun plainReport(shot: PlainSave): ShotReport =
    when (shot) {
        is PlainSave.Failed -> ShotReport.Failed(shot.failure)
        is PlainSave.Saved -> savedReport(shot)
    }

internal fun markedReport(shot: MarkedSave): ShotReport =
    when (shot) {
        is MarkedSave.Failed -> ShotReport.Failed(shot.failure)
        is MarkedSave.Saved -> markedSavedReport(shot)
    }

private fun savedReport(shot: PlainSave.Saved): ShotReport =
    ShotReport.Printed(
        shot.path.toString(),
        savedScreenshotJson(shot.path, shot.result),
        screenCaptureNotes(shot.result),
    )

private fun markedSavedReport(shot: MarkedSave.Saved): ShotReport =
    ShotReport.Printed(
        markedScreenshotText(shot.output),
        markedScreenshotJson(shot.output),
        screenCaptureNotes(shot.output.result) + shot.notes,
    )

internal fun savedScreenshotJson(
    path: Path,
    result: CommandResult.ScreenshotResult,
): JsonObject = JsonObject(mapOf(pathField(path)) + screenshotJson(result).fields)

internal fun screenshotJson(result: CommandResult.ScreenshotResult): JsonObject =
    jsonObjectOf(
        "width" to jsonNumber(result.width.toLong()),
        "height" to jsonNumber(result.height.toLong()),
        "scale" to JsonNumber(result.scale),
        "method" to JsonString(result.method.wireName()),
    )

internal data class MarkedScreenshotOutput(
    val path: Path,
    val result: CommandResult.ScreenshotResult,
    val numbered: NumberedWindow,
)

internal fun markedScreenshotJson(marked: MarkedScreenshotOutput): JsonObject =
    JsonObject(mapOf(pathField(marked.path)) + numberedScreenshotJson(marked.result, marked.numbered).fields)

internal fun numberedScreenshotJson(
    result: CommandResult.ScreenshotResult,
    numbered: NumberedWindow,
): JsonObject {
    val markFields =
        mapOf(
            "window" to jsonNumber(numbered.index.toLong()),
            "marks" to MarkListPrinter.json(numbered.choice.nodes),
        )
    return JsonObject(screenshotJson(result).fields + markFields)
}

internal fun markedScreenshotText(marked: MarkedScreenshotOutput): String =
    (listOf(marked.path.toString()) + MarkListPrinter.lines(marked.numbered.choice.nodes)).joinToString("\n")

private fun pathField(path: Path): Pair<String, JsonString> = "path" to JsonString(path.toString())
