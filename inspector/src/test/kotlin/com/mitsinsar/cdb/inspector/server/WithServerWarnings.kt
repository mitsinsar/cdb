package com.mitsinsar.cdb.inspector.server

import java.util.concurrent.CopyOnWriteArrayList
import java.util.logging.Handler
import java.util.logging.Level
import java.util.logging.LogRecord
import java.util.logging.Logger

private const val HTTP_SERVER_LOGGER = "com.sun.net.httpserver"

data class WithServerWarnings<T>(
    val result: T,
    val warnings: List<String>,
)

fun <T> withServerWarnings(action: () -> T): WithServerWarnings<T> {
    val logger = Logger.getLogger(HTTP_SERVER_LOGGER)
    val warnings = CopyOnWriteArrayList<String>()
    val handler = WarningRecorder(warnings)
    logger.addHandler(handler)
    try {
        return WithServerWarnings(action(), warnings.toList())
    } finally {
        logger.removeHandler(handler)
    }
}

private class WarningRecorder(
    private val warnings: MutableList<String>,
) : Handler() {
    override fun publish(record: LogRecord) {
        if (record.level.intValue() >= Level.WARNING.intValue()) warnings += record.message
    }

    override fun flush() = Unit

    override fun close() = Unit
}
