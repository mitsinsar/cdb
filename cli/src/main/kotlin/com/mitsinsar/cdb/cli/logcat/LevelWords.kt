package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.protocol.response.LogLevel

private val LEVEL_WORDS: Map<String, LogLevel> =
    mapOf(
        "TRACE" to LogLevel.TRACE,
        "FINEST" to LogLevel.TRACE,
        "FINER" to LogLevel.TRACE,
        "DEBUG" to LogLevel.DEBUG,
        "FINE" to LogLevel.DEBUG,
        "CONFIG" to LogLevel.DEBUG,
        "INFO" to LogLevel.INFO,
        "WARN" to LogLevel.WARN,
        "WARNING" to LogLevel.WARN,
        "ERROR" to LogLevel.ERROR,
        "SEVERE" to LogLevel.ERROR,
        "FATAL" to LogLevel.ERROR,
    )

private val LEVEL_WORD_PATTERN = Regex("\\b(${LEVEL_WORDS.keys.joinToString("|")})\\b").toPattern()

internal fun levelWordIn(text: String): LogLevel? {
    val searchEnd = minOf(text.length, LEVEL_WORD_SEARCH_CHARS)
    val matcher = LEVEL_WORD_PATTERN.matcher(text).region(0, searchEnd).useTransparentBounds(true)
    if (!matcher.find()) return null
    return LEVEL_WORDS[matcher.group(1)]
}
