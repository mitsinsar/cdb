package dev.cdb.protocol.request

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.JsonObject

internal fun HostCommand.toHostJson(): JsonObject =
    when (this) {
        is ClipboardCommand -> toClipboardJson()
        is Command.Logs -> toLogsJson()
        Command.Quit -> jsonObject(COMMAND_FIELD to wireName.toJson())
    }

internal fun FieldReader.readHostCommand(name: String): HostCommand? = readClipboard(name) ?: readLogsOrQuit(name)

private fun FieldReader.readLogsOrQuit(name: String): HostCommand? =
    when (name) {
        COMMAND_LOGS -> readLogs()
        COMMAND_QUIT -> Command.Quit
        else -> null
    }
