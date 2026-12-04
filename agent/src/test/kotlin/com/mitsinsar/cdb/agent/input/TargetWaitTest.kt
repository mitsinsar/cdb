package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.protocol.request.DEFAULT_WAIT_POLL_MS
import com.mitsinsar.cdb.protocol.request.NO_TARGET_WAIT_MS
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.concurrent.TimeUnit

private const val MISS = "miss"
private const val FOUND = "found"
private const val REFUSED = "refused"
private const val WAIT_MS = 1_000L
private const val SHORT_WAIT_MS = 250L
private val pollNanos = TimeUnit.MILLISECONDS.toNanos(DEFAULT_WAIT_POLL_MS)

class TargetWaitTest {
    private var nowNanos = 0L
    private val sleeps = mutableListOf<Long>()
    private val targetWait =
        TargetWait(
            nanoTime = { nowNanos },
            sleepNanos = { nanos ->
                sleeps += nanos
                nowNanos += nanos
            },
        )
    private val connected = ClientLink { false }
    private var readCount = 0

    @Test
    fun `reads once when the wait is zero`() {
        val result = readUntilFound(TargetWaitRequest(NO_TARGET_WAIT_MS, connected), listOf(MISS, FOUND))

        assertEquals(MISS, result)
        assertEquals(1, readCount)
    }

    @Test
    fun `returns the first found result without sleeping`() {
        val result = readUntilFound(TargetWaitRequest(WAIT_MS, connected), listOf(FOUND))

        assertEquals(FOUND, result)
        assertEquals(emptyList<Long>(), sleeps)
    }

    @Test
    fun `rereads until the target is found`() {
        val result = readUntilFound(TargetWaitRequest(WAIT_MS, connected), listOf(MISS, MISS, FOUND))

        assertEquals(FOUND, result)
        assertEquals(listOf(pollNanos, pollNanos), sleeps)
    }

    @Test
    fun `returns the last miss when the wait runs out`() {
        val result = readUntilFound(TargetWaitRequest(WAIT_MS, connected), List(100) { MISS })

        assertEquals(MISS, result)
        assertEquals(TimeUnit.MILLISECONDS.toNanos(WAIT_MS), nowNanos)
    }

    @Test
    fun `stops waiting when the client disconnects`() {
        var checksLeft = 2
        val leavingClient = ClientLink { --checksLeft < 0 }

        readUntilFound(TargetWaitRequest(WAIT_MS, leavingClient), List(100) { MISS })

        assertEquals(3, readCount)
    }

    @Test
    fun `never sleeps past the deadline`() {
        readUntilFound(TargetWaitRequest(SHORT_WAIT_MS, connected), List(100) { MISS })

        assertEquals(listOf(pollNanos, pollNanos, TimeUnit.MILLISECONDS.toNanos(SHORT_WAIT_MS) - 2 * pollNanos), sleeps)
    }

    @Test
    fun `answers a miss that waiting cannot fix at once`() {
        val result = readUntilFound(TargetWaitRequest(WAIT_MS, connected), listOf(REFUSED, FOUND))

        assertEquals(REFUSED, result)
        assertEquals(1, readCount)
    }

    private fun readUntilFound(
        request: TargetWaitRequest,
        results: List<String>,
    ): String {
        val reads = ArrayDeque(results)
        val read = {
            readCount++
            reads.removeFirst()
        }
        return targetWait.readUntilFound(request, read) { result -> result == MISS }
    }
}
