package dev.cdb.mcp.tools.cdb

import dev.cdb.mcp.tools.ToolContent
import dev.cdb.mcp.tools.ToolOutcome
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ScreenshotToolTest {
    @Test
    fun `returns a screenshot as image content`() {
        val json = JsonObject(mapOf("width" to JsonNumber(640.0)))
        val tools = FakeCdbTools(ToolAnswer.Succeeded("640×480 at scale 2", json, image = "iVBORw0KGgo="))

        val outcome = tools.call("screenshot", """{"window":"Main"}""")

        val content = listOf(ToolContent.Text("640×480 at scale 2"), ToolContent.Image("iVBORw0KGgo="))
        assertEquals(ToolOutcome.Result(content, json, isError = false), outcome)
        assertEquals(listOf(ScreenshotRequest(window = "Main")), tools.requests)
    }

    @Test
    fun `reads the marks flag`() {
        val tools = FakeCdbTools()

        tools.call("screenshot", """{"marks":true}""")

        assertEquals(listOf(ScreenshotRequest(marks = true)), tools.requests)
    }
}
