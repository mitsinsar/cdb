package dev.cdb.protocol.request

import dev.cdb.protocol.codec.FROM_FIELD
import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.STEPS_FIELD
import dev.cdb.protocol.codec.TO_FIELD
import dev.cdb.protocol.codec.child
import dev.cdb.protocol.codec.int
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.long
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.JsonObject

private const val HOLD_FIELD = "holdMs"
private const val DURATION_FIELD = "durationMs"

internal fun Command.LongPress.toLongPressJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        TARGET_FIELD to target.toJsonObject(),
        WINDOW_FIELD to window?.toJsonObject(),
        HOLD_FIELD to holdMs.toJson(),
    )

internal fun Command.Drag.toDragJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        FROM_FIELD to from.toJsonObject(),
        TO_FIELD to to.toJsonObject(),
        WINDOW_FIELD to window?.toJsonObject(),
        STEPS_FIELD to steps.toJson(),
        DURATION_FIELD to durationMs.toJson(),
    )

internal fun FieldReader.readLongPress(): Command.LongPress =
    Command.LongPress(readPointerTarget(), readOptionalWindow(), long(HOLD_FIELD))

internal fun FieldReader.readDrag(): Command.Drag =
    Command.Drag(
        from = child(FROM_FIELD).readTapTarget(),
        to = child(TO_FIELD).readTapTarget(),
        window = readOptionalWindow(),
        steps = int(STEPS_FIELD),
        durationMs = long(DURATION_FIELD),
    )
