package dev.cdb.protocol.request

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.json.JsonObject

internal fun AppCommand.toAppJson(): JsonObject =
    when (this) {
        is ClipboardCommand -> toClipboardJson()
        is Command.Logs -> toLogsJson()
    }

internal fun FieldReader.readAppCommand(name: String): AppCommand? = readClipboard(name) ?: readLogsCommand(name)

private fun FieldReader.readLogsCommand(name: String): Command.Logs? = if (name == COMMAND_LOGS) readLogs() else null
