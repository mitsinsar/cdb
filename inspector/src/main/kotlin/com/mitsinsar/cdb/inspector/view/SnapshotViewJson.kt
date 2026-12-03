package com.mitsinsar.cdb.inspector.view

import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNull
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.response.CommandResult

internal const val CAPTURED_STATE = "captured"
internal const val NO_WINDOW_STATE = "noWindow"
internal const val FAILED_STATE = "failed"

internal fun capturedJson(view: SnapshotView): JsonObject {
    val captured = view.captured
    return JsonObject(
        mapOf(
            "state" to JsonString(CAPTURED_STATE),
            "app" to JsonString(captured.appLabel),
            "window" to windowJson(captured),
            "image" to imageJson(captured.screenshot),
            "durationMs" to JsonNumber(captured.durationMs.toDouble()),
            "isTreeComplete" to JsonBoolean(captured.screenshot.isTreeComplete),
            "notes" to JsonArray(captured.notes.map(::JsonString)),
            "nodes" to JsonArray(view.rows.map(::rowJson)),
            "hitOrder" to JsonArray(view.hitOrder.map { id -> JsonNumber(id.toDouble()) }),
            "findings" to JsonArray(view.findings.map(::findingJson)),
            "summary" to JsonString(view.summary),
        ),
    )
}

internal fun noWindowJson(message: String): JsonObject = messageJson(NO_WINDOW_STATE, message)

internal fun failedJson(message: String): JsonObject = messageJson(FAILED_STATE, message)

private fun windowJson(captured: CapturedWindow): JsonObject =
    JsonObject(mapOf("index" to JsonNumber(captured.tree.index.toDouble()), "title" to JsonString(captured.tree.title)))

private fun imageJson(screenshot: CommandResult.ScreenshotResult): JsonObject =
    JsonObject(
        mapOf(
            "pngBase64" to JsonString(screenshot.pngBase64),
            "width" to JsonNumber(screenshot.width.toDouble()),
            "height" to JsonNumber(screenshot.height.toDouble()),
            "scale" to JsonNumber(screenshot.scale),
            "method" to JsonString(screenshot.method.wireName()),
        ),
    )

private fun rowJson(row: NodeRow): JsonObject =
    JsonObject(
        mapOf(
            "id" to JsonNumber(row.id.toDouble()),
            "path" to JsonString(row.path),
            "depth" to JsonNumber(row.depth.toDouble()),
            "line" to JsonString(row.line),
            "isShowing" to JsonBoolean(row.isShowing),
            "area" to (row.area?.let(::areaJson) ?: JsonNull),
            "problem" to (row.problem?.let { problem -> JsonString(problem.wireName) } ?: JsonNull),
            "properties" to JsonArray(row.properties.map(::propertyJson)),
        ),
    )

private fun areaJson(area: Area): JsonObject =
    JsonObject(
        mapOf(
            "left" to JsonNumber(area.left),
            "top" to JsonNumber(area.top),
            "width" to JsonNumber(area.width),
            "height" to JsonNumber(area.height),
        ),
    )

private fun propertyJson(property: Pair<String, String>): JsonArray =
    JsonArray(listOf(JsonString(property.first), JsonString(property.second)))

private fun findingJson(finding: FindingRow): JsonObject =
    JsonObject(
        mapOf(
            "id" to JsonNumber(finding.id.toDouble()),
            "problem" to JsonString(finding.problem.wireName),
            "text" to JsonString(finding.text),
        ),
    )
