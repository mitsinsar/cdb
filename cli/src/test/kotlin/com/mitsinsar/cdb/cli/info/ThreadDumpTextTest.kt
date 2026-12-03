package com.mitsinsar.cdb.cli.info

import com.mitsinsar.cdb.protocol.process.ThreadState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ThreadDumpTextTest {
    @Test
    fun `marks the event thread`() {
        val text = threadDumpText(listOf(ThreadLine(EVENT_THREAD.copy(isStackCut = false), isEventThread = true)))

        assertEquals(
            "\"AWT-EventQueue-0\" event thread, waiting on java.util.concurrent.CountDownLatch\$Sync@5e2de80c\n" +
                "    at java.base@21.0.11/jdk.internal.misc.Unsafe.park(Native Method)",
            text,
        )
    }

    @Test
    fun `marks a daemon thread`() {
        val text = threadDumpText(listOf(ThreadLine(DAEMON_THREAD, isEventThread = false)))

        assertEquals(
            "\"cdb-agent-worker\" daemon, runnable\n" +
                "    at java.management@21.0.11/sun.management.ThreadImpl.dumpThreads0(Native Method)",
            text,
        )
    }

    @Test
    fun `names the lock and its owner`() {
        val sleeping = WORKER_THREAD.copy(state = ThreadState.TIMED_WAITING, frames = emptyList())

        val text = threadDumpText(listOf(ThreadLine(sleeping, isEventThread = false)))

        assertEquals("\"worker-1\" timed waiting on java.lang.Object@1a2b3c owned by \"main\"", text)
    }

    @Test
    fun `says when frames were cut`() {
        val text = threadDumpText(listOf(ThreadLine(EVENT_THREAD, isEventThread = true)))

        assertEquals("    (more frames not shown)", text.lines().last())
    }
}
