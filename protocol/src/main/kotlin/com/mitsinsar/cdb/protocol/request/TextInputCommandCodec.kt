package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.children
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalBoolean
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.toJsonArray
import com.mitsinsar.cdb.protocol.json.JsonObject

private const val TEXT_FIELD = "text"
private const val KEYS_FIELD = "keys"
private const val CLEAR_FIELD = "clear"

internal fun Command.Type.toTypeJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        TEXT_FIELD to text.toJson(),
        TARGET_FIELD to target?.toJsonObject(),
        WINDOW_FIELD to window?.toJsonObject(),
        CLEAR_FIELD to clear.takeIf { isCleared -> isCleared }?.toJson(),
        TARGET_WAIT_FIELD to targetWaitMs.toTargetWaitJson(),
        SCROLL_INTO_VIEW_FIELD to scrollIntoView.toScrollIntoViewJson(),
    )

internal fun Command.Key.toKeyJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        KEYS_FIELD to keys.map { keyPress -> keyPress.toJsonObject() }.toJsonArray(),
        TARGET_FIELD to target?.toJsonObject(),
        WINDOW_FIELD to window?.toJsonObject(),
        TARGET_WAIT_FIELD to targetWaitMs.toTargetWaitJson(),
        SCROLL_INTO_VIEW_FIELD to scrollIntoView.toScrollIntoViewJson(),
    )

internal fun FieldReader.readType(): Command.Type {
    val text = string(TEXT_FIELD)
    val clear = optionalBoolean(CLEAR_FIELD) ?: false
    if (text.isEmpty() && !clear) reject(TEXT_FIELD, "must not be empty unless clear is set")
    return Command.Type(
        text = text,
        target = readOptionalElementTarget(),
        window = readOptionalWindow(),
        clear = clear,
        targetWaitMs = readTargetWaitMs(),
        scrollIntoView = readScrollIntoView(),
    )
}

internal fun FieldReader.readKey(): Command.Key {
    val keys = children(KEYS_FIELD).map { reader -> reader.readKeyPress() }
    if (keys.isEmpty()) reject(KEYS_FIELD, "must not be empty")
    return Command.Key(
        keys = keys,
        target = readOptionalElementTarget(),
        window = readOptionalWindow(),
        targetWaitMs = readTargetWaitMs(),
        scrollIntoView = readScrollIntoView(),
    )
}
