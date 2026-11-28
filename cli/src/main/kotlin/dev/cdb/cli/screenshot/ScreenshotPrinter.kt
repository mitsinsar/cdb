package dev.cdb.cli.screenshot

import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.protocol.codec.wireName
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.toJsonText
import dev.cdb.protocol.response.CommandResult
import java.nio.file.Path

internal fun savedScreenshotJson(
    path: Path,
    result: CommandResult.ScreenshotResult,
): String =
    jsonObjectOf(
        "path" to JsonString(path.toString()),
        "width" to jsonNumber(result.width.toLong()),
        "height" to jsonNumber(result.height.toLong()),
        "scale" to JsonNumber(result.scale),
        "method" to JsonString(result.method.wireName()),
    ).toJsonText()
