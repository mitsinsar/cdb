package dev.cdb.mcp.tools.cdb

import dev.cdb.mcp.tools.ToolContent
import dev.cdb.mcp.tools.ToolOutcome
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DevicesToolTest {
    @Test
    fun `returns the apps as structured content under apps`() {
        val apps = JsonArray(listOf(JsonObject(mapOf("name" to JsonString("Notes")))))
        val tools = FakeCdbTools(ToolAnswer.Succeeded("Notes  pid 42", apps))

        val outcome = tools.call("devices")

        val expected =
            ToolOutcome.Result(
                listOf(ToolContent.Text("Notes  pid 42")),
                JsonObject(mapOf("apps" to apps)),
                isError = false,
            )
        assertEquals(expected, outcome)
    }

    @Test
    fun `returns a failure as an error result with the message`() {
        val tools = FakeCdbTools(ToolAnswer.Failed("No app is running."))

        val outcome = tools.call("devices")

        assertEquals(ToolOutcome.Result(listOf(ToolContent.Text("No app is running.")), null, isError = true), outcome)
    }
}
