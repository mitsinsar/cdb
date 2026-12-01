package dev.cdb.protocol.response

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.json.JsonObject

internal fun AppResult.toAppJson(): JsonObject =
    when (this) {
        is ClipboardResult -> toClipboardJson()
        is CommandResult.LogBatch -> toLogBatchJson()
    }

internal fun FieldReader.readAppResult(kind: String): AppResult? = readClipboardResult(kind) ?: readLogsResult(kind)

private fun FieldReader.readLogsResult(kind: String): CommandResult.LogBatch? =
    if (kind ==
        KIND_LOGS
    ) {
        readLogBatch()
    } else {
        null
    }
