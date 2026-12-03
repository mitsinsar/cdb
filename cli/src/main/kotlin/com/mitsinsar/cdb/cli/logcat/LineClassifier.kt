package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.protocol.response.LogEntry
import com.mitsinsar.cdb.protocol.response.LogLevel
import com.mitsinsar.cdb.protocol.response.LogSource
import java.time.Instant
import java.time.format.DateTimeParseException

internal class LineClassifier {
    private val lastMarks = mutableMapOf<LineSource, LineMark>()

    fun classify(line: TextLine): LogLine {
        val classified = classifyLine(line, lastMarks[line.source])
        lastMarks[line.source] = LineMark(classified.level, classified.isUncaught)
        return classified
    }

    fun fromEntry(entry: LogEntry): LogLine {
        val level = entry.level ?: return classify(entry.toTextLine())
        return entry.toStructuredLine(level)
    }
}

private fun LogEntry.toTextLine(): TextLine =
    TextLine(seq = seq, time = instantOrNull(time), source = lineSourceOf(source), thread = thread, text = message)

private fun LogEntry.toStructuredLine(level: LogLevel): LogLine =
    LogLine(
        seq = seq,
        time = instantOrNull(time),
        level = level,
        source = lineSourceOf(source),
        thread = thread,
        logger = logger,
        message = message,
        stackTrace = stackTrace?.trimEnd('\r', '\n'),
        isUncaught = source == LogSource.UNCAUGHT,
        isContinuation = false,
    )

private fun lineSourceOf(source: LogSource): LineSource =
    when (source) {
        LogSource.STDOUT -> LineSource.STDOUT
        LogSource.STDERR -> LineSource.STDERR
        LogSource.JUL -> LineSource.JUL
        LogSource.UNCAUGHT -> LineSource.UNCAUGHT
        LogSource.UNKNOWN -> LineSource.UNKNOWN
    }

// A later agent may send a time this cdb cannot read; the line is still worth showing, without its time.
private fun instantOrNull(time: String): Instant? =
    try {
        Instant.parse(time)
    } catch (unreadable: DateTimeParseException) {
        null
    }
