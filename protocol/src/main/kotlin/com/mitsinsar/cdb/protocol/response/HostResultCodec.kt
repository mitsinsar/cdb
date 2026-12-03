package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.json.JsonObject

internal fun HostResult.toHostJson(): JsonObject =
    when (this) {
        is ClipboardResult -> toClipboardJson()
        is CommandResult.LogBatch -> toLogBatchJson()
        is CommandResult.QuitRequested -> toQuitJson()
        is CommandResult.ProcessReport -> toProcessJson()
    }

internal fun FieldReader.readHostResult(kind: String): HostResult? =
    readClipboardResult(kind) ?: readLogsOrQuitResult(kind)

private fun FieldReader.readLogsOrQuitResult(kind: String): HostResult? =
    when (kind) {
        KIND_LOGS -> readLogBatch()
        KIND_QUIT_REQUESTED -> readQuitRequested()
        KIND_PROCESS -> readProcessReport()
        else -> null
    }
