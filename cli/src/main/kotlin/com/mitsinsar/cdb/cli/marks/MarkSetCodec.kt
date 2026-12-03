package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonParseResult
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.parseJson
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.tree.Bounds
import java.time.Instant

internal const val MARK_FILE_VERSION = 1L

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
            is JsonParseResult.Parsed -> decodeMarkFile(parsed.value)
        }
}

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
