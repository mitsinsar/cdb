package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.protocol.response.LogLevel
import java.time.Instant

internal enum class LineSource { STDOUT, STDERR, JUL, UNCAUGHT, LOG, UNKNOWN }

internal data class LogLine(
    val seq: Long,
    val time: Instant?,
    val level: LogLevel,
    val source: LineSource,
    val thread: String?,
    val logger: String?,
    val message: String,
    val stackTrace: String?,
    val isUncaught: Boolean,
    val isContinuation: Boolean,
)

internal data class TextLine(
    val seq: Long,
    val time: Instant?,
    val source: LineSource,
    val thread: String?,
    val text: String,
)
