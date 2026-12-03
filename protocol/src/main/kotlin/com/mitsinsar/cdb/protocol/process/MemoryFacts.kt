package com.mitsinsar.cdb.protocol.process

data class MemoryFacts(
    val heap: MemoryUse,
    val nonHeap: MemoryUse,
)

data class MemoryUse(
    val usedBytes: Long,
    val committedBytes: Long,
    val maxBytes: Long?,
)
