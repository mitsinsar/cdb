package dev.cdb.cli.record

import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import java.nio.file.Path

private const val GIF_FORMAT_NAME = "gif"
private const val FRAMES_FORMAT_NAME = "frames"

internal fun recordedText(recorded: Recorded): String = RecordText.recorded(recorded.path, recorded.summary)

internal fun recordedJson(recorded: Recorded): JsonObject =
    jsonObjectOf(
        "path" to JsonString(recorded.path.toString()),
        "format" to JsonString(formatNameOf(recorded.output)),
        "frames" to jsonNumber(recorded.summary.frames.toLong()),
        "durationMs" to jsonNumber(recorded.summary.durationMs),
        "width" to jsonNumber(recorded.width.toLong()),
        "height" to jsonNumber(recorded.height.toLong()),
        "scale" to JsonNumber(recorded.summary.scale),
        "stoppedBy" to JsonString(recorded.summary.stoppedBy.wireName),
        "failedFrames" to
            jsonNumber(
                recorded.summary.failures.count
                    .toLong(),
            ),
    )

internal data class Recorded(
    val path: Path,
    val output: RecordOutput,
    val summary: RecordSummary,
    val width: Int,
    val height: Int,
)

internal fun formatNameOf(output: RecordOutput): String =
    when (output) {
        is RecordOutput.Gif -> GIF_FORMAT_NAME
        is RecordOutput.Frames -> FRAMES_FORMAT_NAME
    }
