package com.mitsinsar.cdb.cli.launchrecord

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class LaunchRecordQueryTest {
    private val sample = sampleRecord(launchId = "id-sample", name = "SampleAppKt", pid = 111L)
    private val other =
        sampleRecord(launchId = "id-other", name = "Other", pid = 222L).copy(startedAt = "2026-12-01T09:00:00Z")
    private val records = listOf(sample, other)

    @Test
    fun `finds a record by name pid or launch id`() {
        assertEquals(other, findRecord(records, "Other"))
        assertEquals(other, findRecord(records, "222"))
        assertEquals(other, findRecord(records, "id-other"))
    }

    @Test
    fun `prefers the newest record with the name`() {
        val older = sample.copy(launchId = "id-older", startedAt = "2026-11-30T10:00:00Z")

        assertEquals(sample, findRecord(listOf(older, sample), "SampleAppKt"))
    }

    @Test
    fun `orders records by time when their fractions of a second differ in length`() {
        val earlier = sample.copy(launchId = "id-earlier", startedAt = "2026-12-01T10:00:00.120Z")
        val later = sample.copy(launchId = "id-later", startedAt = "2026-12-01T10:00:00.1205Z")

        assertEquals(listOf(later, earlier), newestFirst(listOf(earlier, later)))
    }

    @Test
    fun `puts a record with an unreadable time last`() {
        val unreadable = sample.copy(launchId = "id-unreadable", startedAt = "yesterday")

        assertEquals(listOf(sample, unreadable), newestFirst(listOf(unreadable, sample)))
    }

    @Test
    fun `takes the newest record when no query is given`() {
        assertEquals(sample, findRecord(listOf(other, sample), null))
    }

    @Test
    fun `finds nothing for an unknown name`() {
        assertNull(findRecord(records, "Missing"))
    }
}
