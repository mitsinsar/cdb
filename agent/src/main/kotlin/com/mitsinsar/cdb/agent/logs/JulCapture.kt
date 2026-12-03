package com.mitsinsar.cdb.agent.logs

import com.mitsinsar.cdb.protocol.response.LogSource
import java.time.Instant
import java.util.logging.Formatter
import java.util.logging.Handler
import java.util.logging.LogRecord

internal class JulCapture(
    sink: (CapturedLine) -> Unit,
) : Handler() {
    @Volatile
    private var activeSink: ((CapturedLine) -> Unit)? = sink

    fun stopRecording() {
        activeSink = null
    }

    override fun publish(record: LogRecord?) {
        val sink = activeSink ?: return
        if (record == null) return
        guardRecording { sink(lineOrStandIn(record)) }
    }

    override fun flush() = Unit

    override fun close() = Unit

    private fun lineOrStandIn(record: LogRecord): CapturedLine =
        runCatching { lineOf(record) }.getOrElse { failure -> standInUnlessFatal(record, failure) }

    private fun lineOf(record: LogRecord): CapturedLine =
        CapturedLine(
            time = record.instant,
            source = LogSource.JUL,
            level = logLevelOf(record.level.intValue()),
            thread = Thread.currentThread().name,
            logger = record.loggerName,
            message = cappedMessage(formattedMessage(record)),
            stackTrace = record.thrown?.let(::stackTraceText),
        )

    private fun standInUnlessFatal(
        record: LogRecord,
        failure: Throwable,
    ): CapturedLine {
        if (failure is VirtualMachineError) throw failure
        return standInLine(record, failure)
    }

    private fun standInLine(
        record: LogRecord,
        failure: Throwable,
    ): CapturedLine =
        CapturedLine(
            time = Instant.now(),
            source = LogSource.JUL,
            level = logLevelOf(record.level.intValue()),
            thread = Thread.currentThread().name,
            logger = record.loggerName,
            message = "cdb could not record a log record: ${failure.javaClass.name}",
            stackTrace = null,
        )
}

// Formatter.formatMessage is synchronized on older JDKs, 11 among them: one formatter shared across publishes
// would make every logging thread in the host wait on one lock while it runs the host's parameter toString()s.
private fun formattedMessage(record: LogRecord): String = MessageFormatter().formatMessage(record) ?: ""

private class MessageFormatter : Formatter() {
    override fun format(record: LogRecord): String = formatMessage(record) ?: ""
}

internal fun installJulCapture(
    rootHandlers: RootHandlers,
    sink: (CapturedLine) -> Unit,
): () -> Unit {
    val capture = JulCapture(sink)
    rootHandlers.add(capture)
    return {
        capture.stopRecording()
        rootHandlers.remove(capture)
    }
}
