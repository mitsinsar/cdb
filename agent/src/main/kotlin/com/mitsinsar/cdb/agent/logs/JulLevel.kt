package com.mitsinsar.cdb.agent.logs

import com.mitsinsar.cdb.protocol.response.LogLevel

private const val SEVERE_VALUE = 1_000
private const val WARNING_VALUE = 900
private const val INFO_VALUE = 800
private const val FINE_VALUE = 500

internal fun logLevelOf(julLevelValue: Int): LogLevel =
    when {
        julLevelValue >= SEVERE_VALUE -> LogLevel.ERROR
        julLevelValue >= WARNING_VALUE -> LogLevel.WARN
        julLevelValue >= INFO_VALUE -> LogLevel.INFO
        julLevelValue >= FINE_VALUE -> LogLevel.DEBUG
        else -> LogLevel.TRACE
    }
