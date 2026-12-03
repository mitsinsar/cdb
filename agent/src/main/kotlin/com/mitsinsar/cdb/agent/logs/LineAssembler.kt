package com.mitsinsar.cdb.agent.logs

import java.nio.charset.Charset

internal const val LOG_LINE_MAX_BYTES = 16_384

private const val NEWLINE = '\n'.code.toByte()
private const val CARRIAGE_RETURN = '\r'.code.toByte()

internal class LineAssembler(
    private val charset: Charset,
    private val emit: (String) -> Unit,
) {
    private val pending = ByteArray(LOG_LINE_MAX_BYTES)
    private var pendingCount = 0
    private var isRightAfterCut = false

    fun accept(
        bytes: ByteArray,
        offset: Int,
        length: Int,
    ) {
        for (index in offset until offset + length) {
            acceptByte(bytes[index])
        }
    }

    private fun acceptByte(byte: Byte) {
        if (byte == NEWLINE) return endLine()
        isRightAfterCut = false
        pending[pendingCount] = byte
        pendingCount++
        if (pendingCount == LOG_LINE_MAX_BYTES) cutLine()
    }

    private fun endLine() {
        if (isRightAfterCut && pendingCount == 0) {
            isRightAfterCut = false
            return
        }
        emitPending(lengthWithoutCarriageReturn())
    }

    private fun cutLine() {
        emitPending(pendingCount)
        isRightAfterCut = true
    }

    private fun lengthWithoutCarriageReturn(): Int {
        val endsWithCarriageReturn = pendingCount > 0 && pending[pendingCount - 1] == CARRIAGE_RETURN
        return if (endsWithCarriageReturn) pendingCount - 1 else pendingCount
    }

    private fun emitPending(length: Int) {
        val line = String(pending, 0, length, charset)
        pendingCount = 0
        emit(line)
    }
}
