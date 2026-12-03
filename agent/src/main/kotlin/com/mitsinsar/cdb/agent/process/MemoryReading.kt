package com.mitsinsar.cdb.agent.process

import com.mitsinsar.cdb.protocol.process.MemoryFacts
import com.mitsinsar.cdb.protocol.process.MemoryUse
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
