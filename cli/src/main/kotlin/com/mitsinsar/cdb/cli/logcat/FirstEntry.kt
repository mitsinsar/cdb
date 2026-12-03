package com.mitsinsar.cdb.cli.logcat

internal fun firstEntry(lines: List<LogLine>): List<LogLine> {
    val first = lines.firstOrNull() ?: return emptyList()
    return listOf(first) + lines.drop(1).takeWhile(LogLine::isContinuation)
}
