package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.boolean
import com.mitsinsar.cdb.protocol.codec.children
import com.mitsinsar.cdb.protocol.codec.enumChoiceOr
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.long
import com.mitsinsar.cdb.protocol.codec.optionalString
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.toJsonArray
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.json.JsonObject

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
