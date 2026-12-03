package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.protocol.response.LogLevel

internal fun sampleLine(
    message: String,
    level: LogLevel = LogLevel.INFO,
    source: LineSource = LineSource.STDOUT,
): LogLine =
    LogLine(
        seq = 1L,
        time = null,
        level = level,
        source = source,
        thread = null,
        logger = null,
        message = message,
        stackTrace = null,
        isUncaught = false,
        isContinuation = false,
    )

internal fun LogLine.continuing(): LogLine = copy(isContinuation = true)
