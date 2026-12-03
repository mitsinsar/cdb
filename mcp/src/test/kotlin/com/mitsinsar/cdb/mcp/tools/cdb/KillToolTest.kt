package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.mcp.tools.ToolOutcome
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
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
    fun `returns the stopped apps as structured content under results`() {
        val stopped = JsonArray(listOf(JsonObject(mapOf("how" to JsonString("stopped")))))
        val killing = FakeCdbTools(ToolAnswer.Succeeded("Stopped Notes (pid 42)", stopped))

        val outcome = killing.call("kill") as ToolOutcome.Result

        assertEquals(JsonObject(mapOf("results" to stopped)), outcome.structured)
    }
}
