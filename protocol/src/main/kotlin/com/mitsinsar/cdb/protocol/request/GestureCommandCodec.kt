package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject

internal fun GestureCommand.toGestureJson(): JsonObject =
    when (this) {
        is Command.DoubleTap -> pointerJson(target)
        is Command.RightClick -> pointerJson(target)
        is Command.Hover -> pointerJson(target)
        is Command.LongPress -> toLongPressJson()
        is Command.Scroll -> toScrollJson()
        is Command.ScrollTo -> toScrollToJson()
        is Command.ScrollUntil -> toScrollUntilJson()
        is Command.Drag -> toDragJson()
    }

internal fun FieldReader.readGesture(name: String): GestureCommand? =
    when (name) {
        COMMAND_DOUBLE_TAP -> readDoubleTap()
        COMMAND_RIGHT_CLICK -> readRightClick()
        COMMAND_HOVER -> readHover()
        COMMAND_LONG_PRESS -> readLongPress()
        COMMAND_SCROLL -> readScroll()
        COMMAND_SCROLL_TO -> readScrollTo()
        COMMAND_SCROLL_UNTIL -> readScrollUntil()
        COMMAND_DRAG -> readDrag()
        else -> null
    }

internal fun FieldReader.readPointerTarget(): TapTarget = child(TARGET_FIELD).readTapTarget()

private fun FieldReader.readDoubleTap(): Command.DoubleTap =
    Command.DoubleTap(readPointerTarget(), readOptionalWindow(), readTargetWaitMs(), readScrollIntoView())

private fun FieldReader.readRightClick(): Command.RightClick =
    Command.RightClick(readPointerTarget(), readOptionalWindow(), readTargetWaitMs(), readScrollIntoView())

private fun FieldReader.readHover(): Command.Hover =
    Command.Hover(readPointerTarget(), readOptionalWindow(), readTargetWaitMs(), readScrollIntoView())

private fun <T> T.pointerJson(target: TapTarget): JsonObject where T : GestureCommand, T : ScrollsIntoView =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        TARGET_FIELD to target.toJsonObject(),
        WINDOW_FIELD to window?.toJsonObject(),
        TARGET_WAIT_FIELD to targetWaitMs.toTargetWaitJson(),
        SCROLL_INTO_VIEW_FIELD to scrollIntoView.toScrollIntoViewJson(),
    )
