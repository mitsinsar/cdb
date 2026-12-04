package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.stringList
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.toJsonArray
import com.mitsinsar.cdb.protocol.json.JsonObject

private const val CHANGE_FIELD = "change"
private const val PATHS_FIELD = "paths"

internal fun WindowCommand.toWindowJson(): JsonObject =
    when (this) {
        Command.ListWindows -> jsonObject(COMMAND_FIELD to wireName.toJson())
        is Command.ChangeWindow -> toChangeWindowJson()
        is Command.DialogChoose -> toDialogChooseJson()
        is Command.DialogCancel -> toDialogCancelJson()
        is MenuCommand -> toMenuJson()
    }

internal fun FieldReader.readWindowCommand(name: String): WindowCommand? =
    when (name) {
        COMMAND_WINDOWS -> Command.ListWindows
        COMMAND_WINDOW -> Command.ChangeWindow(readOptionalWindow(), child(CHANGE_FIELD).readWindowChange())
        COMMAND_DIALOG_CHOOSE -> Command.DialogChoose(readOptionalWindow(), readDialogPaths())
        COMMAND_DIALOG_CANCEL -> Command.DialogCancel(readOptionalWindow())
        else -> readMenuCommand(name)
    }

private fun Command.ChangeWindow.toChangeWindowJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        WINDOW_FIELD to window?.toJsonObject(),
        CHANGE_FIELD to change.toJsonObject(),
    )

private fun Command.DialogChoose.toDialogChooseJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        WINDOW_FIELD to window?.toJsonObject(),
        PATHS_FIELD to paths.map { path -> path.toJson() }.toJsonArray(),
    )

private fun FieldReader.readDialogPaths(): List<String> {
    val paths = stringList(PATHS_FIELD)
    if (paths.size !in 1..DIALOG_MAX_PATHS) reject(PATHS_FIELD, "must hold between 1 and $DIALOG_MAX_PATHS paths")
    return paths
}

private fun Command.DialogCancel.toDialogCancelJson(): JsonObject =
    jsonObject(COMMAND_FIELD to wireName.toJson(), WINDOW_FIELD to window?.toJsonObject())
