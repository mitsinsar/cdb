package dev.cdb.mcp.tools.cdb

import dev.cdb.mcp.tools.ToolContent
import dev.cdb.mcp.tools.ToolOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DevicesToolTest {
    @Test
    fun `returns the text and the json of a success`() {
        val outcome = FakeCdbTools().call("devices")

        val expected =
            ToolOutcome.Result(
                listOf(ToolContent.Text("done")),
                (defaultAnswer as ToolAnswer.Succeeded).json,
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
