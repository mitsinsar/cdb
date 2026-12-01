package dev.cdb.cli.marks

import dev.cdb.cli.json.JsonFieldReader
import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonParseResult
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue
import dev.cdb.protocol.json.parseJson
import dev.cdb.protocol.json.toJsonText
import dev.cdb.protocol.request.MarkedElement
import dev.cdb.protocol.tree.Bounds
import java.time.Instant

private const val MARK_FILE_VERSION = 1L

internal data class StoredMarkFile(
    val pid: Long,
    val startedAt: String,
    val marks: MarkSet,
)

internal object MarkSetCodec {
    fun encode(
        app: PortFile,
        marks: MarkSet,
        takenAt: Instant,
    ): String =
        jsonObjectOf(
            "version" to jsonNumber(MARK_FILE_VERSION),
            "pid" to jsonNumber(app.pid),
            "startedAt" to JsonString(app.startedAt),
            "takenAt" to JsonString(takenAt.toString()),
            "window" to jsonNumber(marks.window.toLong()),
            "marks" to JsonArray(marks.marks.map { mark -> mark.toJsonObject() }),
        ).toJsonText()

    fun decode(text: String): DecodeResult<StoredMarkFile> =
        when (val parsed = parseJson(text)) {
            is JsonParseResult.Invalid -> DecodeResult.Rejected("it is not valid JSON (${parsed.reason})")
            is JsonParseResult.Parsed -> decodeValue(parsed.value)
        }
}

private fun decodeValue(value: JsonValue): DecodeResult<StoredMarkFile> {
    if (value !is JsonObject) return DecodeResult.Rejected("it is not a JSON object")
    val reader = JsonFieldReader(value)
    val version = reader.long("version")
    reader.problem?.let { problem -> return DecodeResult.Rejected(problem) }
    if (version != MARK_FILE_VERSION) {
        return DecodeResult.Rejected("its version is $version, and this cdb reads version $MARK_FILE_VERSION")
    }
    val stored = reader.readMarkFile()
    reader.problem?.let { problem -> return DecodeResult.Rejected(problem) }
    return DecodeResult.Decoded(stored)
}

private fun JsonFieldReader.readMarkFile(): StoredMarkFile =
    StoredMarkFile(
        pid = long("pid"),
        startedAt = string("startedAt"),
        marks = MarkSet(long("window").toInt(), children("marks").map { mark -> mark.readMark() }),
    )

private fun JsonFieldReader.readMark(): Mark = Mark(long("number").toInt(), child("element").readElement())

private fun JsonFieldReader.readElement(): MarkedElement =
    MarkedElement(
        role = string("role"),
        name = optionalString("name"),
        testTag = optionalString("testTag"),
        windowIndex = long("windowIndex").toInt(),
        bounds = child("bounds").readBounds(),
    )

private fun JsonFieldReader.readBounds(): Bounds = Bounds(double("x"), double("y"), double("width"), double("height"))

private fun Mark.toJsonObject(): JsonObject =
    jsonObjectOf(
        "number" to jsonNumber(number.toLong()),
        "element" to element.toJsonObject(),
    )

private fun MarkedElement.toJsonObject(): JsonObject =
    JsonObject(
        listOfNotNull(
            "role" to JsonString(role),
            name?.let { present -> "name" to JsonString(present) },
            testTag?.let { present -> "testTag" to JsonString(present) },
            "windowIndex" to jsonNumber(windowIndex.toLong()),
            "bounds" to bounds.toJsonObject(),
        ).toMap(),
    )

private fun Bounds.toJsonObject(): JsonObject =
    jsonObjectOf(
        "x" to JsonNumber(x),
        "y" to JsonNumber(y),
        "width" to JsonNumber(width),
        "height" to JsonNumber(height),
    )
