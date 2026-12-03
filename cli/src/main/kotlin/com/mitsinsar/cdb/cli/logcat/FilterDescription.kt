package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.protocol.codec.wireName

private const val FILTER_SEPARATOR = " "

internal fun describeFilters(
    query: LogQuery,
    names: LogcatNames,
): String {
    val filters =
        listOfNotNull(
            levelFilter(query, names),
            query.grep?.let { grep -> "${names.grep} ${quoted(grep)}" },
            names.regex.takeIf { query.isRegex },
            names.uncaught.takeIf { query.isUncaughtOnly },
        )
    if (filters.isEmpty()) return LogExpectationText.NO_FILTER
    return filters.joinToString(FILTER_SEPARATOR)
}

private fun levelFilter(
    query: LogQuery,
    names: LogcatNames,
): String? {
    if (query.minimumLevel == DEFAULT_LEVEL) return null
    return "${names.level} ${query.minimumLevel.wireName()}"
}
