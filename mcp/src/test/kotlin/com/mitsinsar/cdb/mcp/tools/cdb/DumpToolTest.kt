package com.mitsinsar.cdb.mcp.tools.cdb

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DumpToolTest {
    private val tools = FakeCdbTools()

    @Test
    fun `passes filter and max depth through`() {
        tools.call("dump", """{"app":"Notes","window":0,"filter":"save","maxDepth":3}""")

        assertEquals(listOf(DumpRequest(app = "Notes", window = "0", filter = "save", maxDepth = 3)), tools.requests)
    }

    @Test
    fun `rejects a max depth below one`() {
        val outcome = tools.call("dump", """{"maxDepth":0}""")

        assertEquals("\"maxDepth\" must be an integer of at least 1.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects a window that is neither a string nor an integer`() {
        val outcome = tools.call("dump", """{"window":true}""")

        assertEquals("\"window\" must be a string or an integer.", invalidMessageOf(outcome))
    }
}
