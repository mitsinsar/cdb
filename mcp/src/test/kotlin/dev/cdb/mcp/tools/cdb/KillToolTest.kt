package dev.cdb.mcp.tools.cdb

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class KillToolTest {
    private val tools = FakeCdbTools()

    @Test
    fun `passes app and timeout through`() {
        tools.call("kill", """{"app":"Notes","timeoutMs":2000,"noForce":true}""")

        assertEquals(listOf(KillRequest(app = "Notes", timeoutMs = 2000, noForce = true)), tools.requests)
    }
}
