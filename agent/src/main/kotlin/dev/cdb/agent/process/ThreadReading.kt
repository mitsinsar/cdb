package dev.cdb.agent.process

import dev.cdb.protocol.process.ThreadCounts
import dev.cdb.protocol.process.ThreadSnapshot
import java.lang.management.ThreadMXBean

internal fun readThreadCounts(threads: ThreadMXBean): ThreadCounts =
    ThreadCounts(live = threads.threadCount, daemon = threads.daemonThreadCount, peak = threads.peakThreadCount)

internal fun readThreadDump(threads: ThreadMXBean): List<ThreadSnapshot> =
    threads
        .dumpAllThreads(false, false, THREAD_STACK_DEPTH + 1)
        .map { info -> threadSnapshotOf(info, THREAD_STACK_DEPTH) }
