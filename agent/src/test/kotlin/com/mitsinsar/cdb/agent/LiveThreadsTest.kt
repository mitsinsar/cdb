package com.mitsinsar.cdb.agent

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private const val TEST_WAIT_MS = 5_000L

class LiveThreadsTest {
    @Test
    fun `lists a thread started in a nested thread group`() {
        val release = CountDownLatch(1)
        val group = ThreadGroup(ThreadGroup("outer"), "inner")
        val thread = Thread(group, { release.await(TEST_WAIT_MS, TimeUnit.MILLISECONDS) }, "nested-worker")
        thread.start()

        val threads = liveThreads()
        release.countDown()
        thread.join(TEST_WAIT_MS)

        assertTrue(thread in threads)
    }
}
