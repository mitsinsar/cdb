package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.mcp.tools.ToolContent
import com.mitsinsar.cdb.mcp.tools.ToolOutcome
import com.mitsinsar.cdb.protocol.request.TapTarget
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CheckToolsTest {
    private val tools = FakeCdbTools()

    @Test
    fun `passes the selector and the values-only parameter to find`() {
        tools.call("find", """{"text":"Vol","contains":true,"role":"slider","index":1,"valuesOnly":true}""")

        val expected = FindRequest(text = "Vol", contains = true, role = "slider", index = 1, valuesOnly = true)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `passes a point to find`() {
        tools.call("find", """{"at":{"x":56,"y":24}}""")

        assertEquals(listOf(FindRequest(at = TapTarget.At(56.0, 24.0))), tools.requests)
    }

    @Test
    fun `passes a number to find and assert`() {
        tools.call("find", """{"mark":3}""")
        tools.call("assert", """{"mark":3,"enabled":true}""")

        val expected = listOf(FindRequest(mark = 3), AssertRequest(mark = 3, check = CheckArguments(isEnabled = true)))
        assertEquals(expected, tools.requests)
    }

    @Test
    fun `passes the selector and a state check to assert`() {
        tools.call("assert", """{"tag":"remember","checked":true}""")

        val expected = AssertRequest(tag = "remember", check = CheckArguments(isChecked = true))
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `passes the value checks and gone to assert`() {
        tools.call("assert", """{"text":"Volume","valueRegex":"^5","gone":false}""")

        val expected = AssertRequest(text = "Volume", check = CheckArguments(valueRegex = "^5"))
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `passes gone to assert`() {
        tools.call("assert", """{"text":"Saved","gone":true}""")

        assertEquals(listOf(AssertRequest(text = "Saved", isGone = true)), tools.requests)
    }

    @Test
    fun `passes app and window to the accessibility tool`() {
        tools.call("accessibility", """{"app":"Notes","window":1}""")

        assertEquals(listOf(AccessibilityRequest(app = "Notes", window = "1")), tools.requests)
    }

    @Test
    fun `passes the check parameters to wait`() {
        tools.call("wait", """{"text":"Volume","value":"50","disabled":true,"timeoutMs":500}""")

        val check = CheckArguments(value = "50", isDisabled = true)
        assertEquals(listOf(WaitRequest(text = "Volume", check = check, timeoutMs = 500)), tools.requests)
    }

    @Test
    fun `rejects a value that is not a string`() {
        val outcome = tools.call("assert", """{"text":"Volume","value":50}""")

        assertEquals("\"value\" must be a string.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects a state parameter that is not a boolean`() {
        val outcome = tools.call("wait", """{"text":"Volume","enabled":"yes"}""")

        assertEquals("\"enabled\" must be a boolean.", invalidMessageOf(outcome))
    }

    @Test
    fun `answers a failed assert as an error result`() {
        val failed = FakeCdbTools(ToolAnswer.Failed("Volume is not disabled."))

        val outcome = failed.call("assert", """{"text":"Volume","disabled":true}""")

        val expected = ToolOutcome.Result(listOf(ToolContent.Text("Volume is not disabled.")), null, isError = true)
        assertEquals(expected, outcome)
    }

    @Test
    fun `answers a find with no match as an error result`() {
        val failed = FakeCdbTools(ToolAnswer.Failed("No element \"Vol\" in Notes."))

        val outcome = failed.call("find", """{"text":"Vol"}""") as ToolOutcome.Result

        assertEquals(true, outcome.isError)
    }
}
