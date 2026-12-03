package com.mitsinsar.cdb.mcp.tools.cdb

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LogsToolTest {
    private val tools = FakeCdbTools()

    @Test
    fun `reads the logs arguments`() {
        val arguments =
            """{"app":"Notes","level":"warn","grep":"boom","regex":true,"uncaught":true,"limit":50,"after":12}"""

        tools.call("logs", arguments)

        val expected = LogsRequest("Notes", "warn", "boom", regex = true, uncaught = true, limit = 50, after = 12)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `rejects a limit over the maximum`() {
        val outcome = tools.call("logs", """{"limit":1001}""")

        assertEquals("\"limit\" must be an integer from 1 to 1000.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects a level that is not one of the levels`() {
        val outcome = tools.call("logs", """{"level":"loud"}""")

        assertEquals("\"level\" must be one of trace, debug, info, warn, error.", invalidMessageOf(outcome))
    }
}
