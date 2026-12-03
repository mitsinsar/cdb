package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.long
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject

private const val AFTER_FIELD = "after"
private const val LIMIT_FIELD = "limit"
private const val LOGS_MIN_LIMIT = 1

internal fun Command.Logs.toLogsJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        AFTER_FIELD to after.toJson(),
        LIMIT_FIELD to limit.toJson(),
    )

internal fun FieldReader.readLogs(): Command.Logs {
    val after = long(AFTER_FIELD)
    val limit = int(LIMIT_FIELD)
    if (after < 0) reject(AFTER_FIELD, "must not be negative")
    if (limit !in LOGS_MIN_LIMIT..LOGS_MAX_LIMIT) {
        reject(LIMIT_FIELD, "must be between $LOGS_MIN_LIMIT and $LOGS_MAX_LIMIT")
    }
    return Command.Logs(after, limit)
}
