package com.mitsinsar.cdb.agent.startup

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private const val EVENT_QUEUE_THREAD_NAME = "AWT-EventQueue-0"
private const val TEST_WAIT_MS = 5_000L

class UiStartTest {
    @Test
    fun `reports the ui started only when an awt event queue thread is alive`() {
        val release = CountDownLatch(1)
        val eventQueueThread = Thread({ release.await(TEST_WAIT_MS, TimeUnit.MILLISECONDS) }, EVENT_QUEUE_THREAD_NAME)
        val threads = listOf(eventQueueThread)

        val isStartedBefore = hasEventQueueThread(threads)
        eventQueueThread.start()
        val isStartedWhileAlive = hasEventQueueThread(threads)
        release.countDown()
        eventQueueThread.join(TEST_WAIT_MS)
        val isStartedAfter = hasEventQueueThread(threads)

        assertFalse(isStartedBefore)
        assertTrue(isStartedWhileAlive)
        assertFalse(isStartedAfter)
    }
}
