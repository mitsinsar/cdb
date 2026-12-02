package dev.cdb.protocol.request

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.optionalBoolean
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonValue

private const val WITH_THREADS_FIELD = "withThreads"

internal fun HostCommand.toHostJson(): JsonObject =
    when (this) {
        is ClipboardCommand -> toClipboardJson()
        is Command.Logs -> toLogsJson()
        Command.Quit -> jsonObject(COMMAND_FIELD to wireName.toJson())
        is Command.ProcessInfo -> toProcessJson()
    }

internal fun FieldReader.readHostCommand(name: String): HostCommand? = readClipboard(name) ?: readLogsOrQuit(name)

private fun FieldReader.readLogsOrQuit(name: String): HostCommand? =
    when (name) {
        COMMAND_LOGS -> readLogs()
        COMMAND_QUIT -> Command.Quit
        COMMAND_PROCESS -> Command.ProcessInfo(optionalBoolean(WITH_THREADS_FIELD) ?: false)
        else -> null
    }

private fun Command.ProcessInfo.toProcessJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        WITH_THREADS_FIELD to withThreadsJson(),
    )

private fun Command.ProcessInfo.withThreadsJson(): JsonValue? = if (withThreads) withThreads.toJson() else null
