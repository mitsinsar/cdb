package dev.cdb.agent.process

import dev.cdb.protocol.process.MemoryFacts
import dev.cdb.protocol.process.MemoryUse
import java.lang.management.MemoryMXBean
import java.lang.management.MemoryUsage

internal fun readMemoryFacts(memory: MemoryMXBean): MemoryFacts =
    MemoryFacts(heap = memoryUseOf(memory.heapMemoryUsage), nonHeap = memoryUseOf(memory.nonHeapMemoryUsage))

internal fun memoryUseOf(usage: MemoryUsage): MemoryUse =
    MemoryUse(
        usedBytes = usage.used,
        committedBytes = usage.committed,
        maxBytes = usage.max.takeIf { max -> max >= 0 },
    )
