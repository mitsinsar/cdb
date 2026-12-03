package com.mitsinsar.cdb.mcp.tools.cdb

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class InfoToolTest {
    private val tools = FakeCdbTools()

    @Test
    fun `passes app and threads to the info tool`() {
        tools.call("info", """{"app":"Notes","threads":true}""")

        assertEquals(listOf(InfoRequest("Notes", threads = true)), tools.requests)
    }

    @Test
    fun `defaults threads to false`() {
        tools.call("info")

        assertEquals(listOf(InfoRequest()), tools.requests)
    }
}
