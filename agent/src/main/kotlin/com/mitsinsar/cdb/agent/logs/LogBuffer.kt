package com.mitsinsar.cdb.agent.logs

import com.mitsinsar.cdb.protocol.request.LOG_BUFFER_MAX_ENTRIES
import com.mitsinsar.cdb.protocol.response.LogEntry
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

internal const val LOG_BUFFER_MAX_CHARS = 1_048_576
internal const val LOG_BATCH_MAX_CHARS = 1_048_576

internal data class BufferRead(
    val entries: List<LogEntry>,
    val hasMore: Boolean,
)

private data class NumberedLine(
    val seq: Long,
    val line: CapturedLine,
    val charCount: Int,
)

private data class NumberedBatch(
    val lines: List<NumberedLine>,
    val hasMore: Boolean,
)

internal class LogBuffer(
    private val maxEntries: Int = LOG_BUFFER_MAX_ENTRIES,
    private val maxChars: Int = LOG_BUFFER_MAX_CHARS,
) {
    private val lock = ReentrantLock()
    private val lines = ArrayDeque<NumberedLine>()
    private var nextSeq = 1L
    private var heldChars = 0L

    fun append(line: CapturedLine) {
        val charCount = line.charCount()
        lock.withLock {
            lines.addLast(NumberedLine(nextSeq, line, charCount))
            nextSeq++
            heldChars += charCount
            evictOverflow()
        }
    }

    fun after(
        seq: Long,
        limit: Int,
    ): BufferRead {
        val batch = lock.withLock { batchAfter(seq, limit) }
        return BufferRead(batch.lines.map { numbered -> numbered.line.toEntry(numbered.seq) }, batch.hasMore)
    }

    private fun evictOverflow() {
        while (lines.size > maxEntries || (heldChars > maxChars && lines.size > 1)) {
            heldChars -= lines.removeFirst().charCount
        }
    }

    private fun batchAfter(
        seq: Long,
        limit: Int,
    ): NumberedBatch {
        val startIndex = firstIndexAfter(seq)
        val taken = ArrayList<NumberedLine>()
        var batchChars = 0L
        var index = startIndex
        while (index < lines.size && taken.size < limit && fitsInBatch(taken, batchChars, lines[index])) {
            taken.add(lines[index])
            batchChars += lines[index].charCount
            index++
        }
        return NumberedBatch(taken, hasMore = index < lines.size)
    }

    private fun firstIndexAfter(seq: Long): Int {
        val oldest = lines.firstOrNull() ?: return 0
        return (seq - oldest.seq + 1).coerceIn(0L, lines.size.toLong()).toInt()
    }

    private fun fitsInBatch(
        taken: List<NumberedLine>,
        batchChars: Long,
        candidate: NumberedLine,
    ): Boolean = taken.isEmpty() || batchChars + candidate.charCount <= LOG_BATCH_MAX_CHARS
}
