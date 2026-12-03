package com.mitsinsar.cdb.agent.clipboard

import java.io.InputStream
import java.io.Reader
import java.nio.ByteBuffer
import java.nio.CharBuffer

private const val READ_CHUNK_CHARS = 8_192

internal sealed interface FlavorCopy {
    data class Copied(
        val data: HeldData,
        val bytes: Long,
    ) : FlavorCopy

    data class OverLimit(
        val bytes: Long,
    ) : FlavorCopy

    data object Unreadable : FlavorCopy
}

internal fun copyOfData(
    data: Any,
    budgetBytes: Long,
): FlavorCopy =
    when (data) {
        is InputStream -> copyOfStream(data, budgetBytes)
        is Reader -> copyOfReader(data, budgetBytes)
        else -> withinBudget(heldBytesOf(data), budgetBytes) { heldCopyOf(data) }
    }

private fun heldCopyOf(data: Any): HeldData =
    when (data) {
        is ByteArray -> HeldData.ByteArrayCopy(data.copyOf())
        is ByteBuffer -> HeldData.BufferCopy(copyOf(data))
        is CharBuffer -> HeldData.BufferCopy(copyOf(data))
        is List<*> -> HeldData.Reference(data.toList())
        else -> HeldData.Reference(data)
    }

private fun withinBudget(
    bytes: Long,
    budgetBytes: Long,
    copy: () -> HeldData,
): FlavorCopy {
    if (bytes > budgetBytes) return FlavorCopy.OverLimit(bytes)
    return FlavorCopy.Copied(copy(), bytes)
}

private fun copyOfStream(
    stream: InputStream,
    budgetBytes: Long,
): FlavorCopy {
    val bytes = stream.use { source -> source.readNBytes(oneOverBudget(budgetBytes)) }
    return withinBudget(bytes.size.toLong(), budgetBytes) { HeldData.StreamBytes(bytes) }
}

private fun copyOfReader(
    reader: Reader,
    budgetBytes: Long,
): FlavorCopy {
    val text = reader.use { source -> readAtMost(source, budgetBytes / BYTES_PER_CHAR + 1) }
    return withinBudget(text.length * BYTES_PER_CHAR, budgetBytes) { HeldData.ReaderText(text) }
}

private fun oneOverBudget(budgetBytes: Long): Int = (budgetBytes + 1).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()

private fun readAtMost(
    reader: Reader,
    maxChars: Long,
): String {
    val text = StringBuilder()
    val chunk = CharArray(READ_CHUNK_CHARS)
    while (text.length < maxChars) {
        val readCount = reader.read(chunk)
        if (readCount < 0) break
        text.appendRange(chunk, 0, readCount)
    }
    return text.toString()
}

private fun copyOf(buffer: ByteBuffer): ByteBuffer {
    val copy = ByteBuffer.allocate(buffer.remaining()).put(buffer.duplicate())
    return copy.flip()
}

private fun copyOf(buffer: CharBuffer): CharBuffer {
    val copy = CharBuffer.allocate(buffer.remaining()).put(buffer.duplicate())
    return copy.flip()
}
