package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.boolean
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.children
import com.mitsinsar.cdb.protocol.codec.enumChoiceOr
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.stringList
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.toJsonArray
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.request.WINDOW_FIELD
import com.mitsinsar.cdb.protocol.window.WINDOWS_FIELD
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.readWindowInfo
import com.mitsinsar.cdb.protocol.window.toJsonObject

private const val KIND_WINDOWS = "windows"
private const val KIND_WINDOW_CHANGED = "windowChanged"
private const val KIND_WINDOW_CLOSED = "windowClosed"
private const val KIND_FILE_DIALOG_CHOSEN = "fileDialogChosen"
private const val KIND_FILE_DIALOG_CANCELLED = "fileDialogCancelled"
private const val KIND_WINDOW_REFUSED = "windowRefused"

private const val IS_CLOSED_FIELD = "isClosed"
private const val REASON_FIELD = "reason"
private const val PATHS_FIELD = "paths"
private const val FILES_SET_FIELD = "filesSet"

internal fun WindowResult.toWindowJson(): JsonObject =
    when (this) {
        is CommandResult.WindowList -> toListJson()
        is CommandResult.WindowChanged -> windowJson(KIND_WINDOW_CHANGED, window)
        is CommandResult.WindowClosed -> toClosedJson()
        is CommandResult.FileDialogChosen -> toChosenJson()
        is CommandResult.FileDialogCancelled -> windowJson(KIND_FILE_DIALOG_CANCELLED, window)
        is CommandResult.WindowRefused -> toRefusedJson()
        is MenuResult -> toMenuJson()
    }

internal fun FieldReader.readWindowResult(kind: String): WindowResult? =
    when (kind) {
        KIND_WINDOWS -> CommandResult.WindowList(children(WINDOWS_FIELD).map { reader -> reader.readWindowInfo() })
        KIND_WINDOW_CHANGED -> CommandResult.WindowChanged(child(WINDOW_FIELD).readWindowInfo())
        KIND_WINDOW_CLOSED -> readClosed()
        KIND_FILE_DIALOG_CHOSEN -> readChosen()
        KIND_FILE_DIALOG_CANCELLED -> CommandResult.FileDialogCancelled(child(WINDOW_FIELD).readWindowInfo())
        KIND_WINDOW_REFUSED -> readRefused()
        else -> readMenuResult(kind)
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

private fun CommandResult.FileDialogChosen.toChosenJson(): JsonObject =
    JsonObject(
        windowJson(KIND_FILE_DIALOG_CHOSEN, window).fields +
            (PATHS_FIELD to paths.map { path -> path.toJson() }.toJsonArray()) +
            (FILES_SET_FIELD to areFilesSet.toJson()),
    )

private fun FieldReader.readChosen(): CommandResult.FileDialogChosen =
    CommandResult.FileDialogChosen(
        child(WINDOW_FIELD).readWindowInfo(),
        stringList(PATHS_FIELD),
        boolean(FILES_SET_FIELD),
    )
