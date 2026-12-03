package dev.cdb.protocol.request

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.optionalString
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonValue

private const val NAME_FIELD = "name"

internal fun HookCommand.toHookJson(): JsonObject =
    when (this) {
        is Command.ReadState -> jsonObject(COMMAND_FIELD to wireName.toJson(), NAME_FIELD to selection.nameJson())
    }

internal fun FieldReader.readHookCommand(name: String): HookCommand? =
    when (name) {
        COMMAND_STATE -> readReadState()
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

private fun FieldReader.rejectEmpty(
    field: String,
    value: String,
) {
    if (value.isEmpty()) reject(field, "must not be empty")
}
