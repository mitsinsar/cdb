package com.mitsinsar.cdb.cli.logcat

private const val UNCAUGHT_HEADER_START = "Exception in thread \""

private val CONTINUATION_PATTERNS =
    listOf(
        Regex("^\\s+at "),
        Regex("^\\s*(Caused by|Suppressed): "),
        Regex("^\\s+\\.\\.\\. \\d+ more"),
    )

internal fun isUncaughtHeader(text: String): Boolean = text.startsWith(UNCAUGHT_HEADER_START)

internal fun isStackTraceContinuation(text: String): Boolean =
    CONTINUATION_PATTERNS.any { pattern -> pattern.containsMatchIn(text) }
