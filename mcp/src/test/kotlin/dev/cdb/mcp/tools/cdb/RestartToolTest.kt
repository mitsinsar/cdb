package dev.cdb.mcp.tools.cdb

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RestartToolTest {
    private val tools = FakeCdbTools()

    @Test
    fun `reads the restart arguments`() {
        tools.call("restart", """{"app":"Notes","env":{"TOKEN":"abc"},"stopTimeoutMs":1000,"timeoutMs":2000}""")

        val expected = RestartRequest("Notes", mapOf("TOKEN" to "abc"), stopTimeoutMs = 1000, timeoutMs = 2000)
        assertEquals(listOf(expected), tools.requests)
    }
}
