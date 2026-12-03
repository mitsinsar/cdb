package com.mitsinsar.cdb.mcp.tools.cdb

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RestartToolTest {
    private val tools = FakeCdbTools()

    @Test
    fun `reads the restart arguments`() {
        tools.call("restart", """{"app":"Notes","env":{"TOKEN":"abc"},"stopTimeoutMs":1000,"timeoutMs":2000}""")

        val expected = RestartRequest("Notes", mapOf("TOKEN" to "abc"), stopTimeoutMs = 1000, timeoutMs = 2000)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads locale time zone and scale for restart`() {
        tools.call("restart", """{"locale":"fr-FR","timeZone":"system","scale":1.5}""")

        val expected = RestartRequest(locale = "fr-FR", timeZone = "system", scale = ScaleSetting.Value(1.5))
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads the scale system for restart`() {
        tools.call("restart", """{"scale":"system"}""")

        assertEquals(listOf(RestartRequest(scale = ScaleSetting.Text("system"))), tools.requests)
    }
}
