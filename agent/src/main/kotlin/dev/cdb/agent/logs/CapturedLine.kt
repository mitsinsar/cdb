package dev.cdb.agent.logs

import dev.cdb.protocol.response.LogEntry
import dev.cdb.protocol.response.LogLevel
import dev.cdb.protocol.response.LogSource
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
