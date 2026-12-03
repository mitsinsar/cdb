package com.mitsinsar.cdb.agent.logs

import com.mitsinsar.cdb.protocol.response.LogSource
import java.io.PrintStream
import java.time.Instant

internal data class LineRecording(
    val source: LogSource,
    val sink: (CapturedLine) -> Unit,
    val skip: LineFilter,
)

internal class StreamTee(
    val original: PrintStream,
    recording: LineRecording,
) {
    private val charset = charsetOf(original, System.getProperty(encodingPropertyOf(recording.source)))
    private val forwarder = RecordingForwarder(original, LineAssembler(charset, ::record))

    @Volatile
    private var activeRecording: LineRecording? = recording

    val stream: PrintStream = TeePrintStream(forwarder, charset, original)

    fun stopRecording() {
        forwarder.stopRecording()
        activeRecording = null
    }

    private fun record(message: String) {
        val recording = activeRecording ?: return
        if (recording.skip.isSkipped()) return
        recording.sink(streamLine(recording.source, message))
    }

    private fun streamLine(
        source: LogSource,
        message: String,
    ): CapturedLine =
        CapturedLine(
            time = Instant.now(),
            source = source,
            level = null,
            thread = Thread.currentThread().name,
            logger = null,
            message = message,
            stackTrace = null,
        )
}

private fun encodingPropertyOf(source: LogSource): String =
    if (source == LogSource.STDERR) STDERR_ENCODING_PROPERTY else STDOUT_ENCODING_PROPERTY
