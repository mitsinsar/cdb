package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.long
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject

private const val X_FIELD = "x"
private const val Y_FIELD = "y"
private const val WIDTH_FIELD = "width"
private const val HEIGHT_FIELD = "height"
private const val TIMEOUT_FIELD = "timeoutMs"

private const val CHANGE_FOCUS = "focus"
private const val CHANGE_MOVE = "move"
private const val CHANGE_RESIZE = "resize"
private const val CHANGE_MINIMISE = "minimise"
private const val CHANGE_RESTORE = "restore"
private const val CHANGE_CLOSE = "close"

internal fun WindowChange.toJsonObject(): JsonObject =
    when (this) {
        WindowChange.Focus -> kindOnly(CHANGE_FOCUS)
        is WindowChange.Move -> toMoveJson()
        is WindowChange.Resize -> toResizeJson()
        WindowChange.Minimise -> kindOnly(CHANGE_MINIMISE)
        WindowChange.Restore -> kindOnly(CHANGE_RESTORE)
        is WindowChange.Close -> jsonObject(KIND_FIELD to CHANGE_CLOSE.toJson(), TIMEOUT_FIELD to timeoutMs.toJson())
    }

private fun kindOnly(kind: String): JsonObject = jsonObject(KIND_FIELD to kind.toJson())

private fun WindowChange.Move.toMoveJson(): JsonObject =
    jsonObject(KIND_FIELD to CHANGE_MOVE.toJson(), X_FIELD to x.toJson(), Y_FIELD to y.toJson())

private fun WindowChange.Resize.toResizeJson(): JsonObject =
    jsonObject(KIND_FIELD to CHANGE_RESIZE.toJson(), WIDTH_FIELD to width.toJson(), HEIGHT_FIELD to height.toJson())

internal fun FieldReader.readWindowChange(): WindowChange =
    when (val kind = string(KIND_FIELD)) {
        CHANGE_FOCUS -> WindowChange.Focus
        CHANGE_MOVE -> WindowChange.Move(coordinate(X_FIELD), coordinate(Y_FIELD))
        CHANGE_RESIZE -> WindowChange.Resize(windowSize(WIDTH_FIELD), windowSize(HEIGHT_FIELD))
        CHANGE_MINIMISE -> WindowChange.Minimise
        CHANGE_RESTORE -> WindowChange.Restore
        CHANGE_CLOSE -> WindowChange.Close(closeTimeout())
        else -> WindowChange.Focus.also { reject(KIND_FIELD, "has unknown change kind \"$kind\"") }
    }

private fun FieldReader.coordinate(name: String): Int {
    val value = int(name)
    if (value !in -WINDOW_MAX_COORDINATE..WINDOW_MAX_COORDINATE) {
        reject(name, "must be between -$WINDOW_MAX_COORDINATE and $WINDOW_MAX_COORDINATE")
    }
    return value
}

private fun FieldReader.windowSize(name: String): Int {
    val value = int(name)
    if (value !in 1..WINDOW_MAX_SIZE) reject(name, "must be between 1 and $WINDOW_MAX_SIZE")
    return value
}

private fun FieldReader.closeTimeout(): Long {
    val value = long(TIMEOUT_FIELD)
    if (value !in 0..WINDOW_CLOSE_MAX_TIMEOUT_MS) {
        reject(TIMEOUT_FIELD, "must be between 0 and $WINDOW_CLOSE_MAX_TIMEOUT_MS")
    }
    return value
}
