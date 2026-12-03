package com.mitsinsar.cdb.mcp.tools.cdb

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WindowToolTest {
    private val tools = FakeCdbTools()

    @Test
    fun `passes the app to windows`() {
        tools.call("windows", """{"app":"Notes"}""")

        assertEquals(listOf(WindowsRequest(app = "Notes")), tools.requests)
    }

    @Test
    fun `reads a move with x and y`() {
        tools.call("window", """{"app":"Notes","window":"Dialog","action":"move","x":-19000,"y":-19500}""")

        val expected =
            WindowRequest(
                app = "Notes",
                window = "Dialog",
                action = WindowAction.MOVE,
                position = WindowPosition(-19_000, -19_500),
            )
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads a resize with width and height`() {
        tools.call("window", """{"action":"resize","width":400,"height":250}""")

        val expected = WindowRequest(action = WindowAction.RESIZE, size = WindowSize(400, 250))
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads a close with a timeout`() {
        tools.call("window", """{"window":1,"action":"close","timeoutMs":2000}""")

        val expected = WindowRequest(window = "1", action = WindowAction.CLOSE, timeoutMs = 2_000)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `refuses x without move`() {
        val outcome = tools.call("window", """{"action":"focus","x":10}""")

        assertEquals("\"x\" and \"y\" go with \"action\": \"move\" only.", invalidMessageOf(outcome))
    }

    @Test
    fun `refuses a resize without a height`() {
        val outcome = tools.call("window", """{"action":"resize","width":400}""")

        assertEquals("\"action\": \"resize\" needs \"width\" and \"height\".", invalidMessageOf(outcome))
    }

    @Test
    fun `refuses a timeout outside close`() {
        val outcome = tools.call("window", """{"action":"minimise","timeoutMs":100}""")

        assertEquals("\"timeoutMs\" goes with \"action\": \"close\" only.", invalidMessageOf(outcome))
    }

    @Test
    fun `refuses an unknown action`() {
        val outcome = tools.call("window", """{"action":"maximise"}""")

        assertEquals(
            "\"action\" must be one of focus, move, resize, minimise, restore, close.",
            invalidMessageOf(outcome),
        )
    }

    @Test
    fun `requires the action`() {
        val outcome = tools.call("window", """{"window":"Dialog"}""")

        assertEquals("\"action\" is required.", invalidMessageOf(outcome))
    }

    @Test
    fun `refuses a size outside the limits`() {
        val outcome = tools.call("window", """{"action":"resize","width":0,"height":600}""")

        assertEquals("\"width\" must be an integer from 1 to 16384.", invalidMessageOf(outcome))
    }
}
