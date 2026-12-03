package com.mitsinsar.cdb.agent.process

import com.mitsinsar.cdb.agent.awaitCondition
import com.mitsinsar.cdb.protocol.process.ThreadState
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.lang.management.ManagementFactory
import java.lang.management.ThreadInfo
import java.util.concurrent.CountDownLatch

private const val FULL_DEPTH = Int.MAX_VALUE
private const val SHORT_DEPTH = 2

class ThreadSnapshotsTest {
    private val release = CountDownLatch(1)
    private val parked = Thread({ release.await() }, "parked-on-latch").apply { isDaemon = true }
    private val monitor = Any()
    private val isMonitorHeld = CountDownLatch(1)
    private val holder = Thread(::holdMonitorUntilReleased, "holding-monitor").apply { isDaemon = true }
    private val blocked = Thread({ synchronized(monitor) {} }, "blocked-on-monitor").apply { isDaemon = true }

    @AfterEach
    fun releaseThreads() {
        release.countDown()
        listOf(parked, holder, blocked).forEach(Thread::join)
    }

    @ParameterizedTest
    @MethodSource("states")
    fun `maps each thread state`(
        state: Thread.State,
        expected: ThreadState,
    ) {
        assertEquals(expected, threadStateOf(state))
    }

    @Test
    fun `names the lock a waiting thread waits on`() {
        val snapshot = threadSnapshotOf(parkedThreadInfo(), THREAD_STACK_DEPTH)

        assertEquals(ThreadState.WAITING, snapshot.state)
        assertTrue(snapshot.lock.orEmpty().startsWith("java.util.concurrent.CountDownLatch"), "Lock: ${snapshot.lock}")
    }

    @Test
    fun `names no lock owner when the lock has none`() {
        val snapshot = threadSnapshotOf(parkedThreadInfo(), THREAD_STACK_DEPTH)

        assertNull(snapshot.lockOwner)
    }

    @Test
    fun `names the thread that owns the lock a blocked thread waits on`() {
        val snapshot = threadSnapshotOf(blockedThreadInfo(), THREAD_STACK_DEPTH)

        assertEquals(ThreadState.BLOCKED, snapshot.state)
        assertEquals("holding-monitor", snapshot.lockOwner)
    }

    @Test
    fun `keeps at most the given number of frames and says it cut them`() {
        val info = parkedThreadInfo()

        val snapshot = threadSnapshotOf(info, SHORT_DEPTH)

        assertEquals(info.stackTrace.take(SHORT_DEPTH).map { frame -> frame.toString() }, snapshot.frames)
        assertTrue(snapshot.isStackCut)
    }

    @Test
    fun `does not mark a stack of exactly the given depth as cut`() {
        val info = parkedThreadInfo()

        val snapshot = threadSnapshotOf(info, info.stackTrace.size)

        assertEquals(info.stackTrace.size, snapshot.frames.size)
        assertFalse(snapshot.isStackCut)
    }

    private fun parkedThreadInfo(): ThreadInfo {
        parked.start()
        val threads = ManagementFactory.getThreadMXBean()
        val isParked = awaitCondition { threads.getThreadInfo(parked.id)?.threadState == Thread.State.WAITING }
        check(isParked) { "The thread never parked" }
        return threads.getThreadInfo(longArrayOf(parked.id), false, false, FULL_DEPTH).single()
    }

    private fun blockedThreadInfo(): ThreadInfo {
        holder.start()
        isMonitorHeld.await()
        blocked.start()
        val threads = ManagementFactory.getThreadMXBean()
        val isBlocked = awaitCondition { threads.getThreadInfo(blocked.id)?.threadState == Thread.State.BLOCKED }
        check(isBlocked) { "The thread never blocked" }
        return threads.getThreadInfo(longArrayOf(blocked.id), false, false, FULL_DEPTH).single()
    }

    private fun holdMonitorUntilReleased() {
        synchronized(monitor) {
            isMonitorHeld.countDown()
            release.await()
        }
    }

    companion object {
        @JvmStatic
        fun states(): List<Arguments> =
            listOf(
                Arguments.of(Thread.State.NEW, ThreadState.NEW),
                Arguments.of(Thread.State.RUNNABLE, ThreadState.RUNNABLE),
                Arguments.of(Thread.State.BLOCKED, ThreadState.BLOCKED),
                Arguments.of(Thread.State.WAITING, ThreadState.WAITING),
                Arguments.of(Thread.State.TIMED_WAITING, ThreadState.TIMED_WAITING),
                Arguments.of(Thread.State.TERMINATED, ThreadState.TERMINATED),
            )
    }
}
