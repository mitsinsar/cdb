package com.mitsinsar.cdb.mcp.tools.cdb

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
    fun `passes role and regex with the element to wait for`() {
        tools.call("wait", """{"text":"^Saved","role":"label","regex":true}""")

        assertEquals(listOf(WaitRequest(text = "^Saved", role = "label", regex = true)), tools.requests)
    }

    @Test
    fun `passes a number to wait`() {
        tools.call("wait", """{"mark":3,"gone":true}""")

        assertEquals(listOf(WaitRequest(mark = 3, gone = true)), tools.requests)
    }

    @Test
    fun `leaves durations unset when they are not given`() {
        tools.call("wait", """{"idle":true}""")

        assertEquals(listOf(WaitRequest(idle = true)), tools.requests)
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
