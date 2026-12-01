package dev.cdb.cli.screenshot

import dev.cdb.cli.marks.MarkListPrinter
import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.protocol.codec.wireName
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.response.CommandResult
import java.nio.file.Path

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
