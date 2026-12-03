package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.client.samplePortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MemoryMarkStoreTest {
    private val app = samplePortFile(pid = 4812, name = "SampleAppKt")

    @Test
    fun `loads what it saved`() {
        val store = MemoryMarkStore()
        store.save(app, sampleMarkSet())

        val loaded = store.load(app)

        assertEquals(StoredMarks.Found(sampleMarkSet()), loaded)
    }

    @Test
    fun `keeps apps apart`() {
        val store = MemoryMarkStore()
        store.save(app, sampleMarkSet())

        val loaded = store.load(samplePortFile(pid = 4813, name = "OtherAppKt"))

        assertEquals(StoredMarks.None, loaded)
    }

    @Test
    fun `loads nothing for another process with the same pid`() {
        val store = MemoryMarkStore()
        store.save(app, sampleMarkSet())

        val loaded = store.load(app.copy(startedAt = "2026-12-01T11:00:00Z"))

        assertEquals(StoredMarks.None, loaded)
    }

    @Test
    fun `loads nothing after it forgot the numbers`() {
        val store = MemoryMarkStore()
        store.save(app, sampleMarkSet())

        store.forget(app)

        assertEquals(StoredMarks.None, store.load(app))
    }
}
