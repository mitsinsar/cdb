package dev.cdb.agent.startup

private const val EVENT_QUEUE_THREAD_PREFIX = "AWT-EventQueue"
private const val THREAD_SLOTS_PER_ACTIVE_THREAD = 2
private const val CAPACITY_GROWTH_FACTOR = 2

internal fun interface UiStart {
    fun isStarted(): Boolean
}

// Looks at thread names only: loading any java.awt class here could be the first AWT touch in the host app.
// Enumerates thread groups rather than Thread.getAllStackTraces(), which pauses every thread to walk its stack.
internal object AwtEventQueueThreadCheck : UiStart {
    override fun isStarted(): Boolean = hasEventQueueThread(liveThreads())
}

internal fun hasEventQueueThread(threads: Collection<Thread>): Boolean =
    threads.any { thread -> thread.isAlive && thread.name.startsWith(EVENT_QUEUE_THREAD_PREFIX) }

private fun liveThreads(): List<Thread> {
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
