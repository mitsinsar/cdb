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
): JsonObject = JsonObject(mapOf("path" to JsonString(path.toString())) + screenshotJson(result).fields)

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

internal fun markedScreenshotJson(marked: MarkedScreenshotOutput): JsonObject {
    val markFields =
        mapOf(
            "window" to jsonNumber(marked.numbered.index.toLong()),
            "marks" to MarkListPrinter.json(marked.numbered.choice.nodes),
        )
    return JsonObject(savedScreenshotJson(marked.path, marked.result).fields + markFields)
}

internal fun markedScreenshotText(marked: MarkedScreenshotOutput): String =
    (listOf(marked.path.toString()) + MarkListPrinter.lines(marked.numbered.choice.nodes)).joinToString("\n")
