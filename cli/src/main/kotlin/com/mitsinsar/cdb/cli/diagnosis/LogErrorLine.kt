package com.mitsinsar.cdb.cli.diagnosis

import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.Path
import java.nio.file.StandardOpenOption

internal const val LOG_TAIL_BYTES = 64 * 1024
private val ERROR_MARKERS = listOf("Exception", "Error:", "no java.instrument")

internal fun lastErrorLine(logText: String): String? =
    logText.lines().lastOrNull { line -> ERROR_MARKERS.any { marker -> marker in line } }?.trim()

internal fun lastErrorLineIn(log: Path): String? {
    val tail = readTail(log) ?: return null
    return lastErrorLine(tail)
}

private fun readTail(log: Path): String? =
    try {
        FileChannel.open(log, StandardOpenOption.READ).use(::tailOf)
    } catch (ignoredUnreadableLog: IOException) {
        null
    }

private fun tailOf(channel: FileChannel): String {
    val start = (channel.size() - LOG_TAIL_BYTES).coerceAtLeast(0L)
    val buffer = ByteBuffer.allocate((channel.size() - start).toInt())
    channel.read(buffer, start)
    val text = String(buffer.array(), 0, buffer.position(), Charsets.UTF_8)
    if (start == 0L) return text
    return text.substringAfter('\n')
}
