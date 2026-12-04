package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.stringList
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.toJsonStrings
import com.mitsinsar.cdb.protocol.json.JsonObject

internal const val MENU_PATH_FIELD = "path"

internal fun MenuCommand.toMenuJson(): JsonObject =
    when (this) {
        is Command.ListMenu -> jsonObject(COMMAND_FIELD to wireName.toJson(), WINDOW_FIELD to window?.toJsonObject())
        is Command.InvokeMenu -> toInvokeJson()
    }

internal fun FieldReader.readMenuCommand(name: String): MenuCommand? =
    when (name) {
        COMMAND_MENU -> Command.ListMenu(readOptionalWindow())
        COMMAND_MENU_INVOKE -> Command.InvokeMenu(readOptionalWindow(), readMenuPath())
        else -> null
    }

private fun Command.InvokeMenu.toInvokeJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        WINDOW_FIELD to window?.toJsonObject(),
        MENU_PATH_FIELD to path.toJsonStrings(),
    )

private fun FieldReader.readMenuPath(): List<String> {
    val path = stringList(MENU_PATH_FIELD)
    if (path.isEmpty()) reject(MENU_PATH_FIELD, "must name at least one menu entry")
    return path
}
