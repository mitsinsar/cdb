package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.protocol.response.LogLevel

internal data class LogQuery(
    val minimumLevel: LogLevel,
    val grep: String?,
    val isRegex: Boolean,
    val isUncaughtOnly: Boolean,
)
