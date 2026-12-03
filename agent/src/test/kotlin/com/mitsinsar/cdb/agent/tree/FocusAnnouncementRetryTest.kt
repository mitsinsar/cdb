package com.mitsinsar.cdb.agent.tree

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.concurrent.TimeUnit

class FocusAnnouncementRetryTest {
    private var nowNanos = 0L
    private val retry = FocusAnnouncementRetry({ nowNanos }, sleepNanos = { nanos -> nowNanos += nanos })

    @Test
    fun `reads once when the read is not during an announcement`() {
        val reads = ArrayDeque(listOf("whole tree"))

        val result = retry.readAfterAnnouncement({ reads.removeFirst() }) { read -> read == "focused element" }

        assertEquals("whole tree", result)
    }

    @Test
    fun `reads again until the announcement is over`() {
        val reads = ArrayDeque(listOf("focused element", "focused element", "whole tree"))

        val result = retry.readAfterAnnouncement({ reads.removeFirst() }) { read -> read == "focused element" }

        assertEquals("whole tree", result)
    }

    @Test
    fun `gives up with the last read when the announcement outlasts the limit`() {
        val result = retry.readAfterAnnouncement({ "focused element" }) { read -> read == "focused element" }

        assertEquals("focused element", result)
        assertEquals(TimeUnit.MILLISECONDS.toNanos(FOCUS_ANNOUNCEMENT_LIMIT_MS), nowNanos)
    }
}
