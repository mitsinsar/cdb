package com.mitsinsar.cdb.mcp.tools.cdb

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class QuitToolTest {
    private val tools = FakeCdbTools()

    @Test
    fun `reads the quit arguments`() {
        tools.call("quit", """{"app":"Notes","timeoutMs":500}""")

        assertEquals(listOf(QuitRequest("Notes", 500)), tools.requests)
    }

    @Test
    fun `passes force`() {
        tools.call("quit", """{"force":true}""")

        assertEquals(listOf(QuitRequest(force = true)), tools.requests)
    }
}
