package com.mitsinsar.cdb.agent.wait

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PollDelayTest {
    @Test
    fun `waits the poll interval when the last walk was quick`() {
        assertEquals(100L, nextPollDelayNanos(pollNanos = 100L, lastEdtNanos = 10L))
    }

    @Test
    fun `waits four times the last walk when that is longer than the poll interval`() {
        assertEquals(200L, nextPollDelayNanos(pollNanos = 100L, lastEdtNanos = 50L))
    }
}
