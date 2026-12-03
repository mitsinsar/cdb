package com.mitsinsar.cdb.cli.record

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GifDelayTest {
    @Test
    fun `converts milliseconds to hundredths`() {
        val delays = listOf(100L, 104L, 105L).map(::gifDelayOf)

        assertEquals(listOf(10, 10, 11), delays)
    }

    @Test
    fun `keeps the browser minimum`() {
        assertEquals(GIF_MIN_DELAY_CS, gifDelayOf(5))
    }
}
