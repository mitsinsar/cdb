package com.mitsinsar.cdb.mcp.tools.cdb

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MenuToolTest {
    private val tools = FakeCdbTools()

    @Test
    fun `lists the menu bar with no path`() {
        tools.call("menu", """{"app":"Notes","window":"Main"}""")

        assertEquals(listOf(MenuRequest(app = "Notes", window = "Main", path = emptyList())), tools.requests)
    }

    @Test
    fun `lists the menu bar with an empty path`() {
        tools.call("menu", """{"path":[]}""")

        assertEquals(listOf(MenuRequest()), tools.requests)
    }

    @Test
    fun `chooses an item with a path`() {
        tools.call("menu", """{"path":["View","Work"]}""")

        assertEquals(listOf(MenuRequest(path = listOf("View", "Work"))), tools.requests)
    }

    @Test
    fun `refuses a path with an empty name`() {
        val outcome = tools.call("menu", """{"path":["View",""]}""")

        assertEquals("\"path\" must not hold an empty name.", invalidMessageOf(outcome))
        assertEquals(emptyList<Any>(), tools.requests)
    }

    @Test
    fun `refuses a path that is not an array of strings`() {
        val outcome = tools.call("menu", """{"path":"View"}""")

        assertEquals("\"path\" must be an array of strings.", invalidMessageOf(outcome))
    }
}
