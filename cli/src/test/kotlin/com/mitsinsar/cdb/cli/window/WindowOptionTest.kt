package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.protocol.request.WindowSelector
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WindowOptionTest {
    @Test
    fun `treats a number as a window index`() {
        assertEquals(WindowSelector.ByIndex(2), parseWindowSelector("2"))
    }

    @Test
    fun `treats anything else as a window title`() {
        assertEquals(WindowSelector.ByTitle("Settings 2"), parseWindowSelector("Settings 2"))
    }
}
