package dev.cdb.protocol.request

import dev.cdb.protocol.codec.CONTAINER_FIELD
import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.STEPS_FIELD
import dev.cdb.protocol.codec.enumChoice
import dev.cdb.protocol.codec.int
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.long
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.codec.wireName
import dev.cdb.protocol.json.JsonObject

private const val DIRECTION_FIELD = "direction"
private const val MAX_STEPS_FIELD = "maxSteps"
private const val TIMEOUT_FIELD = "timeoutMs"

internal fun Command.Scroll.toScrollJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        CONTAINER_FIELD to container?.toJsonObject(),
        WINDOW_FIELD to window?.toJsonObject(),
        DIRECTION_FIELD to direction.wireName().toJson(),
        STEPS_FIELD to steps.toJson(),
    )

internal fun Command.ScrollUntil.toScrollUntilJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        TARGET_FIELD to target.toJsonObject(),
        CONTAINER_FIELD to container?.toJsonObject(),
        WINDOW_FIELD to window?.toJsonObject(),
        DIRECTION_FIELD to direction.wireName().toJson(),
        MAX_STEPS_FIELD to maxSteps.toJson(),
        TIMEOUT_FIELD to timeoutMs.toJson(),
    )

internal fun FieldReader.readScroll(): Command.Scroll =
    Command.Scroll(
        container = readOptionalElementTarget(CONTAINER_FIELD),
        window = readOptionalWindow(),
        direction = enumChoice(DIRECTION_FIELD, ScrollDirection.DOWN),
        steps = int(STEPS_FIELD),
    )

internal fun FieldReader.readScrollUntil(): Command.ScrollUntil =
    Command.ScrollUntil(
        target = readElementTarget(),
        container = readOptionalElementTarget(CONTAINER_FIELD),
        window = readOptionalWindow(),
        direction = enumChoice(DIRECTION_FIELD, ScrollDirection.DOWN),
        maxSteps = int(MAX_STEPS_FIELD),
        timeoutMs = long(TIMEOUT_FIELD),
    )
