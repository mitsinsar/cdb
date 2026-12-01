package dev.cdb.protocol.response

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.json.JsonObject

internal fun AppResult.toAppJson(): JsonObject =
    when (this) {
        is ClipboardResult -> toClipboardJson()
        is CommandResult.LogBatch -> toLogBatchJson()
        is CommandResult.QuitRequested -> toQuitJson()
    }

internal fun FieldReader.readAppResult(kind: String): AppResult? =
    readClipboardResult(kind) ?: readLogsOrQuitResult(kind)

private fun FieldReader.readLogsOrQuitResult(kind: String): AppResult? =
    when (kind) {
        KIND_LOGS -> readLogBatch()
        KIND_QUIT_REQUESTED -> readQuitRequested()
        else -> null
    }
