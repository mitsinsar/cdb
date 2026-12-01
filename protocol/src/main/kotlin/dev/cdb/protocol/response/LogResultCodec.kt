package dev.cdb.protocol.response

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.KIND_FIELD
import dev.cdb.protocol.codec.boolean
import dev.cdb.protocol.codec.children
import dev.cdb.protocol.codec.enumChoiceOr
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.long
import dev.cdb.protocol.codec.optionalString
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.codec.toJsonArray
import dev.cdb.protocol.codec.wireName
import dev.cdb.protocol.json.JsonObject

internal const val KIND_LOGS = "logs"

private const val ENTRIES_FIELD = "entries"
private const val LEVEL_FIELD = "level"

internal fun CommandResult.LogBatch.toLogBatchJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_LOGS.toJson(),
        ENTRIES_FIELD to entries.map { entry -> entry.toJsonObject() }.toJsonArray(),
        "hasMore" to hasMore.toJson(),
        "captureStartedAt" to captureStartedAt.toJson(),
        "isNewCapture" to isNewCapture.toJson(),
    )

internal fun FieldReader.readLogBatch(): CommandResult.LogBatch =
    CommandResult.LogBatch(
        entries = children(ENTRIES_FIELD).map { reader -> reader.readLogEntry() },
        hasMore = boolean("hasMore"),
        captureStartedAt = string("captureStartedAt"),
        isNewCapture = boolean("isNewCapture"),
    )

private fun LogEntry.toJsonObject(): JsonObject =
    jsonObject(
        "seq" to seq.toJson(),
        "time" to time.toJson(),
        "source" to source.wireName().toJson(),
        LEVEL_FIELD to level?.wireName()?.toJson(),
        "thread" to thread.toJson(),
        "logger" to logger?.toJson(),
        "message" to message.toJson(),
        "stackTrace" to stackTrace?.toJson(),
    )

private fun FieldReader.readLogEntry(): LogEntry =
    LogEntry(
        seq = long("seq"),
        time = string("time"),
        source = enumChoiceOr("source", LogSource.UNKNOWN),
        level = readOptionalLevel(),
        thread = string("thread"),
        logger = optionalString("logger"),
        message = string("message"),
        stackTrace = optionalString("stackTrace"),
    )

private fun FieldReader.readOptionalLevel(): LogLevel? =
    if (optionalString(LEVEL_FIELD) == null) null else enumChoiceOr(LEVEL_FIELD, LogLevel.UNKNOWN)
