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

    @Test
    fun `rejects force with noForce`() {
        val outcome = tools.call("kill", """{"force":true,"noForce":true}""")

        assertEquals("Give at most one of \"force\" and \"noForce\".", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects force with a timeout`() {
        val outcome = tools.call("kill", """{"force":true,"timeoutMs":100}""")

        assertEquals(
            "\"force\" stops the app at once without asking it to quit, so it takes no \"timeoutMs\".",
            invalidMessageOf(outcome),
        )
    }

    @Test
    fun `rejects all with app`() {
        val outcome = tools.call("kill", """{"all":true,"app":"Notes"}""")

        assertEquals("\"all\" stops every app, so it takes no \"app\".", invalidMessageOf(outcome))
    }
}
