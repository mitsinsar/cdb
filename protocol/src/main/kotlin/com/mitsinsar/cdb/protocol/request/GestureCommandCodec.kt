package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject

internal fun GestureCommand.toGestureJson(): JsonObject =
    when (this) {
        is Command.DoubleTap -> pointerJson(target, window, targetWaitMs)
        is Command.RightClick -> pointerJson(target, window, targetWaitMs)
        is Command.Hover -> pointerJson(target, window, targetWaitMs)
        is Command.LongPress -> toLongPressJson()
        is Command.Scroll -> toScrollJson()
        is Command.ScrollUntil -> toScrollUntilJson()
        is Command.Drag -> toDragJson()
    }

internal fun FieldReader.readGesture(name: String): GestureCommand? =
    when (name) {
        COMMAND_DOUBLE_TAP -> Command.DoubleTap(readPointerTarget(), readOptionalWindow(), readTargetWaitMs())
        COMMAND_RIGHT_CLICK -> Command.RightClick(readPointerTarget(), readOptionalWindow(), readTargetWaitMs())
        COMMAND_HOVER -> Command.Hover(readPointerTarget(), readOptionalWindow(), readTargetWaitMs())
        COMMAND_LONG_PRESS -> readLongPress()
        COMMAND_SCROLL -> readScroll()
        COMMAND_SCROLL_UNTIL -> readScrollUntil()
        COMMAND_DRAG -> readDrag()
        else -> null
    }

internal fun FieldReader.readPointerTarget(): TapTarget = child(TARGET_FIELD).readTapTarget()

private fun GestureCommand.pointerJson(
    target: TapTarget,
    window: WindowSelector?,
    targetWaitMs: Long,
): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        TARGET_FIELD to target.toJsonObject(),
        WINDOW_FIELD to window?.toJsonObject(),
        TARGET_WAIT_FIELD to targetWaitMs.toTargetWaitJson(),
    )
