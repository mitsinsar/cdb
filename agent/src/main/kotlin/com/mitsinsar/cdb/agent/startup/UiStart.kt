package com.mitsinsar.cdb.agent.startup

import com.mitsinsar.cdb.agent.liveThreads

private const val EVENT_QUEUE_THREAD_PREFIX = "AWT-EventQueue"

internal fun interface UiStart {
    fun isStarted(): Boolean
}

// Looks at thread names only: loading any java.awt class here could be the first AWT touch in the host app.
internal object AwtEventQueueThreadCheck : UiStart {
    override fun isStarted(): Boolean = hasEventQueueThread(liveThreads())
}

internal fun hasEventQueueThread(threads: Collection<Thread>): Boolean =
    threads.any { thread -> thread.isAlive && thread.name.startsWith(EVENT_QUEUE_THREAD_PREFIX) }
