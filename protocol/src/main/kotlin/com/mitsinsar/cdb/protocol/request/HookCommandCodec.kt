package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalString
import com.mitsinsar.cdb.protocol.codec.rejectEmpty
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonValue

private const val NAME_FIELD = "name"

internal fun HookCommand.toHookJson(): JsonObject =
    when (this) {
        is Command.ReadState -> jsonObject(COMMAND_FIELD to wireName.toJson(), NAME_FIELD to selection.nameJson())
        Command.ListRoutes -> jsonObject(COMMAND_FIELD to wireName.toJson())
        is Command.Open -> target.toOpenJson(wireName)
    }

internal fun FieldReader.readHookCommand(name: String): HookCommand? =
    when (name) {
        COMMAND_STATE -> readReadState()
        COMMAND_ROUTES -> Command.ListRoutes
        COMMAND_OPEN -> Command.Open(readOpenTarget())
        else -> null
    }

private fun StateSelection.nameJson(): JsonValue? =
    when (this) {
        StateSelection.All -> null
        is StateSelection.Named -> name.toJson()
    }

private fun FieldReader.readReadState(): Command.ReadState {
    val name = optionalString(NAME_FIELD) ?: return Command.ReadState(StateSelection.All)
    rejectEmpty(NAME_FIELD, name)
    return Command.ReadState(StateSelection.Named(name))
}
