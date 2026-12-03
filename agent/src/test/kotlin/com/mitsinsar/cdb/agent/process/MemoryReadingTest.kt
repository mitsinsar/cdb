package com.mitsinsar.cdb.agent.process

import com.mitsinsar.cdb.protocol.process.MemoryUse
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.lang.management.ManagementFactory
import java.lang.management.MemoryUsage

private const val UNDEFINED = -1L

class MemoryReadingTest {
    @Test
    fun `leaves out a max the jvm does not define`() {
        val use = memoryUseOf(MemoryUsage(0L, 10L, 20L, UNDEFINED))

        assertEquals(MemoryUse(usedBytes = 10L, committedBytes = 20L, maxBytes = null), use)
    }

    @Test
    fun `keeps used committed and max`() {
        val use = memoryUseOf(MemoryUsage(0L, 10L, 20L, 40L))

        assertEquals(MemoryUse(usedBytes = 10L, committedBytes = 20L, maxBytes = 40L), use)
    }

    @Test
    fun `reads heap and non-heap from the memory bean`() {
        val facts = readMemoryFacts(ManagementFactory.getMemoryMXBean())

        assertTrue(facts.heap.usedBytes > 0, "Heap: ${facts.heap}")
        assertTrue(facts.nonHeap.usedBytes > 0, "Non-heap: ${facts.nonHeap}")
    }
}
