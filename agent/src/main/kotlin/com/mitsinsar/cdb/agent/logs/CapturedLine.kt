package com.mitsinsar.cdb.agent.logs

import com.mitsinsar.cdb.protocol.response.LogEntry
import com.mitsinsar.cdb.protocol.response.LogLevel
import com.mitsinsar.cdb.protocol.response.LogSource
import java.time.Instant

internal data class CapturedLine(
    val time: Instant,
    val source: LogSource,
    val level: LogLevel?,
    val thread: String,
    val logger: String?,
    val message: String,
    val stackTrace: String?,
)

internal fun CapturedLine.toEntry(seq: Long): LogEntry =
    LogEntry(
        seq = seq,
        time = time.toString(),
        source = source,
        level = level,
        thread = thread,
        logger = logger,
        message = message,
        stackTrace = stackTrace,
    )

internal fun CapturedLine.charCount(): Int = message.length + (stackTrace?.length ?: 0)
