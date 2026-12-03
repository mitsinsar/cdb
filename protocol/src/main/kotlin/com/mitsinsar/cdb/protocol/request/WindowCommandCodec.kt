package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject

private const val CHANGE_FIELD = "change"

internal fun WindowCommand.toWindowJson(): JsonObject =
    when (this) {
        Command.ListWindows -> jsonObject(COMMAND_FIELD to wireName.toJson())
        is Command.ChangeWindow -> toChangeWindowJson()
    }

internal fun FieldReader.readWindowCommand(name: String): WindowCommand? =
    when (name) {
        COMMAND_WINDOWS -> Command.ListWindows
        COMMAND_WINDOW -> Command.ChangeWindow(readOptionalWindow(), child(CHANGE_FIELD).readWindowChange())
        else -> null
    }

private fun Command.ChangeWindow.toChangeWindowJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        WINDOW_FIELD to window?.toJsonObject(),
        CHANGE_FIELD to change.toJsonObject(),
    )
