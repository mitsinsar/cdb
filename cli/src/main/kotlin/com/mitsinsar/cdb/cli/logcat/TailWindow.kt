package com.mitsinsar.cdb.cli.logcat

internal fun lastLines(
    lines: List<LogLine>,
    count: Int?,
): List<LogLine> {
    if (count == null) return lines
    return lines.takeLast(count)
}
