package dev.cdb.mcp.tools.cdb

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WaitToolTest {
    private val tools = FakeCdbTools()

    @Test
    fun `passes the selector and durations through`() {
        tools.call("wait", """{"text":"Saved","changes":true,"timeoutMs":3000,"pollMs":50,"quietForMs":0}""")

        val expected = WaitRequest(text = "Saved", changes = true, timeoutMs = 3000, pollMs = 50, quietForMs = 0)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `leaves durations unset when they are not given`() {
        tools.call("wait", """{"idle":true}""")

        assertEquals(listOf(WaitRequest(idle = true)), tools.requests)
    }

    @Test
    fun `rejects two of gone changes and idle`() {
        val outcome = tools.call("wait", """{"text":"Saved","gone":true,"changes":true}""")

        assertEquals("Give at most one of \"gone\", \"changes\" and \"idle\".", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects idle with a selector`() {
        val outcome = tools.call("wait", """{"idle":true,"tag":"saved"}""")

        assertEquals(
            "\"idle\" waits for the whole app, so it takes no \"text\", \"tag\", \"contains\" or \"index\".",
            invalidMessageOf(outcome),
        )
    }

    @Test
    fun `requires a target unless idle`() {
        val outcome = tools.call("wait", """{"gone":true}""")

        assertEquals("Give exactly one of \"text\" and \"tag\", or \"idle\".", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects gone with an index`() {
        val outcome = tools.call("wait", """{"text":"Saved","gone":true,"index":0}""")

        assertEquals(
            "\"gone\" waits until no element matches at all, so it takes no \"index\".",
            invalidMessageOf(outcome),
        )
    }

    @Test
    fun `rejects a poll shorter than the shortest poll`() {
        val outcome = tools.call("wait", """{"idle":true,"pollMs":0}""")

        assertEquals("\"pollMs\" must be an integer of at least 1.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects a fractional timeout`() {
        val outcome = tools.call("wait", """{"idle":true,"timeoutMs":1.5}""")

        assertEquals("\"timeoutMs\" must be an integer of at least 0.", invalidMessageOf(outcome))
    }
}
