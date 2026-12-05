package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FROM_FIELD
import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.STEPS_FIELD
import com.mitsinsar.cdb.protocol.codec.TO_FIELD
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.double
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.long
import com.mitsinsar.cdb.protocol.codec.optionalChildren
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.toJsonArray
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.tree.Point

private const val HOLD_FIELD = "holdMs"
private const val DURATION_FIELD = "durationMs"
private const val VIA_FIELD = "via"
private const val X_FIELD = "x"
private const val Y_FIELD = "y"

internal fun Command.LongPress.toLongPressJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        TARGET_FIELD to target.toJsonObject(),
        WINDOW_FIELD to window?.toJsonObject(),
        HOLD_FIELD to holdMs.toJson(),
        TARGET_WAIT_FIELD to targetWaitMs.toTargetWaitJson(),
        SCROLL_INTO_VIEW_FIELD to scrollIntoView.toScrollIntoViewJson(),
    )

internal fun Command.Drag.toDragJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        FROM_FIELD to from.toJsonObject(),
        TO_FIELD to to.toJsonObject(),
        WINDOW_FIELD to window?.toJsonObject(),
        STEPS_FIELD to steps.toJson(),
        DURATION_FIELD to durationMs.toJson(),
        VIA_FIELD to viaJson(via),
        TARGET_WAIT_FIELD to targetWaitMs.toTargetWaitJson(),
        SCROLL_INTO_VIEW_FIELD to scrollIntoView.toScrollIntoViewJson(),
    )

private fun viaJson(via: List<Point>): JsonValue? {
    if (via.isEmpty()) return null
    return via.map { point -> point.toPointJson() }.toJsonArray()
}

private fun Point.toPointJson(): JsonObject = jsonObject(X_FIELD to x.toJson(), Y_FIELD to y.toJson())

internal fun FieldReader.readLongPress(): Command.LongPress =
    Command.LongPress(
        target = readPointerTarget(),
        window = readOptionalWindow(),
        holdMs = long(HOLD_FIELD),
        targetWaitMs = readTargetWaitMs(),
        scrollIntoView = readScrollIntoView(),
    )

internal fun FieldReader.readDrag(): Command.Drag =
    Command.Drag(
        from = child(FROM_FIELD).readTapTarget(),
        to = child(TO_FIELD).readTapTarget(),
        window = readOptionalWindow(),
        steps = int(STEPS_FIELD),
        durationMs = long(DURATION_FIELD),
        via = optionalChildren(VIA_FIELD).map { point -> point.readPoint() },
        targetWaitMs = readTargetWaitMs(),
        scrollIntoView = readScrollIntoView(),
    )

private fun FieldReader.readPoint(): Point = Point(double(X_FIELD), double(Y_FIELD))
