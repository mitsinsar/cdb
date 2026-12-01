package dev.cdb.agent.logs

import java.io.OutputStream
import java.io.PrintStream

internal class RecordingForwarder(
    private val original: PrintStream,
    private val assembler: LineAssembler,
) : OutputStream() {
    @Volatile
    private var isRecording = true

    fun stopRecording() {
        isRecording = false
    }

    override fun write(byte: Int) {
        write(byteArrayOf(byte.toByte()), 0, 1)
    }

    override fun write(
        bytes: ByteArray,
        offset: Int,
        length: Int,
    ) {
        original.write(bytes, offset, length)
        if (!isRecording) return
        guardRecording { assembler.accept(bytes, offset, length) }
    }

    override fun flush() {
        original.flush()
    }

    // The original is the host's System.out or System.err: closing it would end the host's output.
    override fun close() {
        original.flush()
    }
}
