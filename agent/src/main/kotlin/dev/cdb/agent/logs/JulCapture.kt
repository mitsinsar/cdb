package dev.cdb.agent.logs

import dev.cdb.protocol.response.LogSource
import java.time.Instant
import java.util.logging.Formatter
import java.util.logging.Handler
import java.util.logging.LogRecord

internal class JulCapture(
    sink: (CapturedLine) -> Unit,
) : Handler() {
    private val formatter = MessageFormatter()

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
        runCatching { lineOf(record) }.getOrElse { failure -> standInLine(record, failure) }

    private fun lineOf(record: LogRecord): CapturedLine =
        CapturedLine(
            time = record.instant,
            source = LogSource.JUL,
            level = logLevelOf(record.level.intValue()),
            thread = Thread.currentThread().name,
            logger = record.loggerName,
            message = cappedMessage(formatter.formatMessage(record) ?: ""),
            stackTrace = record.thrown?.let(::stackTraceText),
        )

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
