package com.mitsinsar.cdb.agent.process

import com.mitsinsar.cdb.protocol.process.ThreadSnapshot
import com.mitsinsar.cdb.protocol.process.ThreadState
import java.lang.management.ThreadInfo

internal const val THREAD_STACK_DEPTH = 32

internal fun threadSnapshotOf(
    info: ThreadInfo,
    depth: Int,
): ThreadSnapshot =
    ThreadSnapshot(
        id = info.threadId,
        name = info.threadName,
        state = threadStateOf(info.threadState),
        isDaemon = info.isDaemon,
        lock = info.lockName,
        lockOwner = info.lockOwnerName,
        frames = info.stackTrace.take(depth).map { frame -> frame.toString() },
        isStackCut = info.stackTrace.size > depth,
    )

internal fun threadStateOf(state: Thread.State): ThreadState =
    when (state) {
        Thread.State.NEW -> ThreadState.NEW
        Thread.State.RUNNABLE -> ThreadState.RUNNABLE
        Thread.State.BLOCKED -> ThreadState.BLOCKED
        Thread.State.WAITING -> ThreadState.WAITING
        Thread.State.TIMED_WAITING -> ThreadState.TIMED_WAITING
        Thread.State.TERMINATED -> ThreadState.TERMINATED
    }
