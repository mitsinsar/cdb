package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.mcp.tools.ToolContent
import com.mitsinsar.cdb.mcp.tools.ToolOutcome
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ScreenshotToolTest {
    @Test
    fun `returns a screenshot as image content`() {
        val json = JsonObject(mapOf("width" to JsonNumber(640.0)))
        val tools = FakeCdbTools(ToolAnswer.Succeeded("640×480 at scale 2", json, images = listOf("iVBORw0KGgo=")))

        val outcome = tools.call("screenshot", """{"window":"Main"}""")

        val content = listOf(ToolContent.Text("640×480 at scale 2"), ToolContent.Image("iVBORw0KGgo="))
        assertEquals(ToolOutcome.Result(content, json, isError = false), outcome)
        assertEquals(listOf(ScreenshotRequest(window = "Main")), tools.requests)
    }

    @Test
    fun `writes one image item per picture`() {
        val json = JsonObject(mapOf("width" to JsonNumber(640.0)))
        val tools = FakeCdbTools(ToolAnswer.Succeeded("two windows", json, images = listOf("first=", "second=")))

        val outcome = tools.call("screenshot", "{}")

        val content =
            listOf(ToolContent.Text("two windows"), ToolContent.Image("first="), ToolContent.Image("second="))
        assertEquals(ToolOutcome.Result(content, json, isError = false), outcome)
    }

    @Test
    fun `reads the marks flag`() {
        val tools = FakeCdbTools()

        tools.call("screenshot", """{"marks":true}""")

        assertEquals(listOf(ScreenshotRequest(marks = true)), tools.requests)
    }

    @Test
    fun `passes an element selector to screenshot`() {
        val tools = FakeCdbTools()

        tools.call("screenshot", """{"text":"Save","contains":true,"role":"push button","index":1,"regex":false}""")

        val expected = ScreenshotRequest(text = "Save", contains = true, role = "push button", index = 1)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads a tag, a mark and all windows`() {
        val tools = FakeCdbTools()

        tools.call("screenshot", """{"tag":"card","mark":3,"allWindows":true}""")

        assertEquals(listOf(ScreenshotRequest(tag = "card", mark = 3, allWindows = true)), tools.requests)
    }

    @Test
    fun `reads output and the compare parameters`() {
        val tools = FakeCdbTools()

        val arguments =
            """{"output":"now.png","compare":"base.png","diff":"d.png","threshold":3,"tolerance":0.5,""" +
                """"masks":["0,0,10,10"],"maskTags":["clock"]}"""
        tools.call("screenshot", arguments)

        val compare = CompareArguments("base.png", "d.png", 3, 0.5, listOf("0,0,10,10"), listOf("clock"))
        assertEquals(listOf(ScreenshotRequest(output = "now.png", compare = compare)), tools.requests)
    }

    @Test
    fun `refuses a negative tolerance`() {
        val outcome = FakeCdbTools().call("screenshot", """{"tolerance":-1}""")

        assertEquals("\"tolerance\" must be a number of at least 0.", invalidMessageOf(outcome))
    }
}
