package com.mitsinsar.cdb.mcp.tools.cdb

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RecordToolTest {
    @Test
    fun `reads start with its settings`() {
        val tools = FakeCdbTools()

        val arguments =
            """{"action":"start","app":"Notes","window":"Main","output":"flow.gif","fps":5,"timeoutMs":2000}"""
        tools.call("record", arguments)

        val expected = RecordRequest(RecordAction.START, "Notes", "Main", "flow.gif", null, 5, 2_000L)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `refuses an unknown action`() {
        val outcome = FakeCdbTools().call("record", """{"action":"pause"}""")

        assertEquals("\"action\" must be one of start, stop.", invalidMessageOf(outcome))
    }

    @Test
    fun `refuses start settings with stop`() {
        val outcome = FakeCdbTools().call("record", """{"action":"stop","output":"flow.gif","fps":5}""")

        assertEquals("\"output\" and \"fps\" go with \"action\": \"start\" only.", invalidMessageOf(outcome))
    }
}
