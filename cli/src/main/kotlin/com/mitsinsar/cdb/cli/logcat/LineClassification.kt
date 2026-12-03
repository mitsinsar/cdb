package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.protocol.response.LogLevel

internal const val LEVEL_WORD_SEARCH_CHARS = 120

internal data class LineMark(
    val level: LogLevel,
    val isUncaught: Boolean,
)

private val UNCAUGHT_HEADER_MARK = LineMark(LogLevel.ERROR, isUncaught = true)

internal fun classifyLine(
    line: TextLine,
    previous: LineMark?,
): LogLine {
    if (isUncaughtHeader(line.text)) return line.toLogLine(UNCAUGHT_HEADER_MARK, isContinuation = false)
    if (previous != null && isStackTraceContinuation(line.text)) return line.toLogLine(previous, isContinuation = true)
    val level = levelWordIn(line.text) ?: defaultLevelOf(line.source)
    return line.toLogLine(LineMark(level, isUncaught = false), isContinuation = false)
}

private fun defaultLevelOf(source: LineSource): LogLevel =
    when (source) {
        LineSource.STDERR -> LogLevel.WARN
        LineSource.UNCAUGHT -> LogLevel.ERROR
        LineSource.STDOUT, LineSource.JUL, LineSource.LOG, LineSource.UNKNOWN -> LogLevel.INFO
    }

private fun TextLine.toLogLine(
    mark: LineMark,
    isContinuation: Boolean,
): LogLine =
    LogLine(
        seq = seq,
        time = time,
        level = mark.level,
        source = source,
        thread = thread,
        logger = null,
        message = text,
        stackTrace = null,
        isUncaught = mark.isUncaught,
        isContinuation = isContinuation,
    )
