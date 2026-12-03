package dev.cdb.mcp.tools.cdb

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HookToolsTest {
    private val tools = FakeCdbTools()

    @Test
    fun `passes app and name to the state tool`() {
        tools.call("state", """{"app":"Notes","name":"counter"}""")

        assertEquals(listOf(StateRequest("Notes", "counter")), tools.requests)
    }

    @Test
    fun `reads no route and no link as the list`() {
        tools.call("open")

        assertEquals(listOf(OpenRequest()), tools.requests)
    }

    @Test
    fun `passes a route with its parameters in order`() {
        tools.call("open", """{"app":"Notes","route":"settings","parameters":{"tab":"privacy","account":"work"}}""")

        val parameters = mapOf("tab" to "privacy", "account" to "work")
        val expected = OpenRequest("Notes", route = "settings", parameters = parameters)
        assertEquals(listOf(expected), tools.requests)
        assertEquals(listOf("tab", "account"), (tools.requests.single() as OpenRequest).parameters.keys.toList())
    }

    @Test
    fun `passes a link`() {
        tools.call("open", """{"link":"cdbsample://dialog"}""")

        assertEquals(listOf(OpenRequest(link = "cdbsample://dialog")), tools.requests)
    }

    @Test
    fun `refuses route and link together`() {
        val outcome = tools.call("open", """{"route":"settings","link":"cdbsample://dialog"}""")

        assertEquals("Give \"route\" or \"link\", not both.", invalidMessageOf(outcome))
    }

    @Test
    fun `refuses parameters without a route`() {
        val outcome = tools.call("open", """{"link":"cdbsample://dialog","parameters":{"tab":"privacy"}}""")

        assertEquals("\"parameters\" goes with \"route\" only.", invalidMessageOf(outcome))
    }

    @Test
    fun `refuses a parameter value that is not a string`() {
        val outcome = tools.call("open", """{"route":"settings","parameters":{"tab":1}}""")

        assertEquals("\"parameters\" must be an object of string values.", invalidMessageOf(outcome))
    }
}
