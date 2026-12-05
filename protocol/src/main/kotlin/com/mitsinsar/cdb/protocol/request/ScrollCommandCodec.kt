package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.CONTAINER_FIELD
import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.STEPS_FIELD
import com.mitsinsar.cdb.protocol.codec.enumChoice
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.long
import com.mitsinsar.cdb.protocol.codec.optionalChild
import com.mitsinsar.cdb.protocol.codec.optionalInt
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.json.JsonObject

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
        TARGET_WAIT_FIELD to targetWaitMs.toTargetWaitJson(),
    )

internal fun Command.ScrollTo.toScrollToJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        TARGET_FIELD to target.toJsonObject(),
        WINDOW_FIELD to window?.toJsonObject(),
        MAX_STEPS_FIELD to maxSteps.toJson(),
        TARGET_WAIT_FIELD to targetWaitMs.toTargetWaitJson(),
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
        container = optionalChild(CONTAINER_FIELD)?.readTapTarget(),
        window = readOptionalWindow(),
        direction = enumChoice(DIRECTION_FIELD, ScrollDirection.DOWN),
        steps = int(STEPS_FIELD),
        targetWaitMs = readTargetWaitMs(),
    )

internal fun FieldReader.readScrollTo(): Command.ScrollTo =
    Command.ScrollTo(
        target = readElementTarget(),
        window = readOptionalWindow(),
        maxSteps = readScrollToMaxSteps(),
        targetWaitMs = readTargetWaitMs(),
    )

private fun FieldReader.readScrollToMaxSteps(): Int {
    val maxSteps = optionalInt(MAX_STEPS_FIELD) ?: return SCROLL_TO_DEFAULT_MAX_STEPS
    if (maxSteps in SCROLL_TO_MIN_STEPS..SCROLL_TO_MAX_STEPS) return maxSteps
    reject(MAX_STEPS_FIELD, "must be between $SCROLL_TO_MIN_STEPS and $SCROLL_TO_MAX_STEPS")
    return SCROLL_TO_DEFAULT_MAX_STEPS
}

internal fun FieldReader.readScrollUntil(): Command.ScrollUntil =
    Command.ScrollUntil(
        target = readElementTarget(),
        container = readOptionalElementTarget(CONTAINER_FIELD),
        window = readOptionalWindow(),
        direction = enumChoice(DIRECTION_FIELD, ScrollDirection.DOWN),
        maxSteps = int(MAX_STEPS_FIELD),
        timeoutMs = long(TIMEOUT_FIELD),
    )
