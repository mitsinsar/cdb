package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.protocol.request.PatternSearch
import com.mitsinsar.cdb.protocol.request.PatternTooExpensiveException
import com.mitsinsar.cdb.protocol.response.LogLevel

private val LEVELS_LOWEST_FIRST = listOf(LogLevel.TRACE, LogLevel.DEBUG, LogLevel.INFO, LogLevel.WARN, LogLevel.ERROR)

internal sealed interface FilterOutcome {
    data class Passed(
        val lines: List<LogLine>,
    ) : FilterOutcome

    data class TooExpensive(
        val pattern: String,
    ) : FilterOutcome
}

internal class LogFilter(
    private val query: LogQuery,
) {
    private val regex = query.grep?.takeIf { query.isRegex }?.let(::Regex)
    private val isHeadShown = mutableMapOf<LineSource, Boolean>()

    fun filter(batch: List<LogLine>): FilterOutcome {
        val matchesText = textMatcher()
        return try {
            FilterOutcome.Passed(batch.filter { line -> admit(line, matchesText) })
        } catch (expensive: PatternTooExpensiveException) {
            FilterOutcome.TooExpensive(expensive.pattern)
        }
    }

    private fun admit(
        line: LogLine,
        matchesText: (String) -> Boolean,
    ): Boolean {
        if (line.isContinuation) return isHeadShown[line.source] ?: false
        val isShown = passes(line, matchesText)
        isHeadShown[line.source] = isShown
        return isShown
    }

    private fun passes(
        line: LogLine,
        matchesText: (String) -> Boolean,
    ): Boolean {
        if (!isAtLeast(line.level, query.minimumLevel)) return false
        if (query.isUncaughtOnly && !line.isUncaught) return false
        return searchedTextOf(line).any(matchesText)
    }

    private fun textMatcher(): (String) -> Boolean {
        val grep = query.grep ?: return { true }
        val pattern = regex ?: return { text -> grep in text }
        return PatternSearch(pattern)::isFoundIn
    }
}

private fun isAtLeast(
    level: LogLevel,
    minimum: LogLevel,
): Boolean {
    if (level == LogLevel.UNKNOWN) return true
    return LEVELS_LOWEST_FIRST.indexOf(level) >= LEVELS_LOWEST_FIRST.indexOf(minimum)
}

private fun searchedTextOf(line: LogLine): List<String> = listOfNotNull(line.message, line.logger, line.stackTrace)
