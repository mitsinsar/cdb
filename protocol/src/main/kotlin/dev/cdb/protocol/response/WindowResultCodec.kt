package dev.cdb.protocol.response

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.KIND_FIELD
import dev.cdb.protocol.codec.boolean
import dev.cdb.protocol.codec.child
import dev.cdb.protocol.codec.children
import dev.cdb.protocol.codec.enumChoiceOr
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.codec.toJsonArray
import dev.cdb.protocol.codec.wireName
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.request.WINDOW_FIELD
import dev.cdb.protocol.window.WINDOWS_FIELD
import dev.cdb.protocol.window.WindowInfo
import dev.cdb.protocol.window.readWindowInfo
import dev.cdb.protocol.window.toJsonObject

private const val KIND_WINDOWS = "windows"
private const val KIND_WINDOW_CHANGED = "windowChanged"
private const val KIND_WINDOW_CLOSED = "windowClosed"
private const val KIND_WINDOW_REFUSED = "windowRefused"

private const val IS_CLOSED_FIELD = "isClosed"
private const val REASON_FIELD = "reason"

internal fun WindowResult.toWindowJson(): JsonObject =
    when (this) {
        is CommandResult.WindowList -> toListJson()
        is CommandResult.WindowChanged -> windowJson(KIND_WINDOW_CHANGED, window)
        is CommandResult.WindowClosed -> toClosedJson()
        is CommandResult.WindowRefused -> toRefusedJson()
    }

internal fun FieldReader.readWindowResult(kind: String): WindowResult? =
    when (kind) {
        KIND_WINDOWS -> CommandResult.WindowList(children(WINDOWS_FIELD).map { reader -> reader.readWindowInfo() })
        KIND_WINDOW_CHANGED -> CommandResult.WindowChanged(child(WINDOW_FIELD).readWindowInfo())
        KIND_WINDOW_CLOSED -> readClosed()
        KIND_WINDOW_REFUSED -> readRefused()
        else -> null
    }

private fun CommandResult.WindowList.toListJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_WINDOWS.toJson(),
        WINDOWS_FIELD to windows.map { info -> info.toJsonObject() }.toJsonArray(),
    )

private fun CommandResult.WindowClosed.toClosedJson(): JsonObject =
    JsonObject(windowJson(KIND_WINDOW_CLOSED, window).fields + (IS_CLOSED_FIELD to isClosed.toJson()))

private fun CommandResult.WindowRefused.toRefusedJson(): JsonObject =
    JsonObject(windowJson(KIND_WINDOW_REFUSED, window).fields + (REASON_FIELD to reason.wireName().toJson()))

private fun windowJson(
    kind: String,
    window: WindowInfo,
): JsonObject = jsonObject(KIND_FIELD to kind.toJson(), WINDOW_FIELD to window.toJsonObject())

private fun FieldReader.readClosed(): CommandResult.WindowClosed =
    CommandResult.WindowClosed(child(WINDOW_FIELD).readWindowInfo(), boolean(IS_CLOSED_FIELD))

private fun FieldReader.readRefused(): CommandResult.WindowRefused =
    CommandResult.WindowRefused(
        child(WINDOW_FIELD).readWindowInfo(),
        enumChoiceOr(REASON_FIELD, WindowRefusal.UNKNOWN),
    )
