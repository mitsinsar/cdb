package com.mitsinsar.cdb.agent

private const val THREAD_SLOTS_PER_ACTIVE_THREAD = 2
private const val CAPACITY_GROWTH_FACTOR = 2

// Enumerates thread groups rather than Thread.getAllStackTraces(), which pauses every thread to walk its stack.
internal fun liveThreads(): List<Thread> {
    val rootGroup = generateSequence(Thread.currentThread().threadGroup) { group -> group.parent }.last()
    return enumerateThreads(rootGroup, rootGroup.activeCount() * THREAD_SLOTS_PER_ACTIVE_THREAD + 1)
}

private tailrec fun enumerateThreads(
    group: ThreadGroup,
    capacity: Int,
): List<Thread> {
    val slots = arrayOfNulls<Thread>(capacity)
    val count = group.enumerate(slots, true)
    if (count == capacity) return enumerateThreads(group, capacity * CAPACITY_GROWTH_FACTOR)
    return slots.take(count).filterNotNull()
}
