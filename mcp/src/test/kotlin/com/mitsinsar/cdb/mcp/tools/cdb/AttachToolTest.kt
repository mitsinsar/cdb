package com.mitsinsar.cdb.mcp.tools.cdb

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AttachToolTest {
    private val tools = FakeCdbTools()

    @Test
    fun `passes app, name and timeout to the tools`() {
        tools.call("attach", """{"app":"4812","name":"Notes","timeoutMs":5000}""")

        assertEquals(listOf(AttachRequest(app = "4812", name = "Notes", timeoutMs = 5000)), tools.requests)
    }

    @Test
    fun `refuses a call without app`() {
        val outcome = tools.call("attach", """{"name":"Notes"}""")

        assertEquals("\"app\" is required.", invalidMessageOf(outcome))
        assertEquals(emptyList<Any>(), tools.requests)
    }
}
