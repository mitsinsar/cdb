package com.mitsinsar.cdb.inspector.server

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ServerTextTest {
    @Test
    fun `names the interval as a second when it is one second`() {
        val words = ServerText.liveInterval(1_000L)

        assertEquals("second", words)
    }

    @Test
    fun `counts the seconds when the interval is longer`() {
        val words = ServerText.liveInterval(2_000L)

        assertEquals("2 seconds", words)
    }
}
