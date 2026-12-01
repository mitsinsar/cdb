package dev.cdb.agent.logs

import dev.cdb.protocol.response.LogSource
import java.io.PrintStream
import java.time.Instant

internal data class LineRecording(
    val source: LogSource,
    val sink: (CapturedLine) -> Unit,
    val skip: LineFilter,
)

internal class StreamTee(
    val original: PrintStream,
    private val recording: LineRecording,
) {
    private val charset = charsetOf(original, System.getProperty(encodingPropertyOf(recording.source)))
    private val forwarder = RecordingForwarder(original, LineAssembler(charset, ::record))

    val stream: PrintStream = PrintStream(forwarder, true, charset)

    fun stopRecording() {
        forwarder.stopRecording()
    }

    private fun record(message: String) {
        if (recording.skip.isSkipped()) return
        recording.sink(streamLine(message))
    }

    private fun streamLine(message: String): CapturedLine =
        CapturedLine(
            time = Instant.now(),
            source = recording.source,
            level = null,
            thread = Thread.currentThread().name,
            logger = null,
            message = message,
            stackTrace = null,
        )
}

private fun encodingPropertyOf(source: LogSource): String =
    if (source == LogSource.STDERR) STDERR_ENCODING_PROPERTY else STDOUT_ENCODING_PROPERTY
