package com.mitsinsar.cdb.protocol.response

data class LogEntry(
    val seq: Long,
    val time: String,
    val source: LogSource,
    val level: LogLevel?,
    val thread: String,
    val logger: String?,
    val message: String,
    val stackTrace: String?,
)

enum class LogSource { STDOUT, STDERR, JUL, UNCAUGHT, UNKNOWN }

enum class LogLevel { TRACE, DEBUG, INFO, WARN, ERROR, UNKNOWN }
