package com.mitsinsar.cdb.agent.server

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets

internal const val END_OF_STREAM = -1
private const val NEWLINE = '\n'.code

internal sealed interface LineRead {
    data class Line(
        val text: String,
    ) : LineRead

    data object TooLong : LineRead

    data object EndOfStream : LineRead
}

internal class BoundedLineReader(
    private val input: InputStream,
    private val maxBytes: Int,
) {
    fun readLine(): LineRead {
        val buffer = ByteArrayOutputStream()
        while (buffer.size() <= maxBytes) {
            val nextByte = input.read()
            if (nextByte == END_OF_STREAM) return lastLine(buffer)
            if (nextByte == NEWLINE) return LineRead.Line(buffer.toString(StandardCharsets.UTF_8))
            buffer.write(nextByte)
        }
        return LineRead.TooLong
    }

    private fun lastLine(buffer: ByteArrayOutputStream): LineRead {
        if (buffer.size() == 0) return LineRead.EndOfStream
        return LineRead.Line(buffer.toString(StandardCharsets.UTF_8))
    }
}
