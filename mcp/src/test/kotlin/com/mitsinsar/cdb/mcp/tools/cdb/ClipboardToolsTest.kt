package com.mitsinsar.cdb.mcp.tools.cdb

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ClipboardToolsTest {
    private val tools = FakeCdbTools()

    @Test
    fun `passes the app to clipboard-get`() {
        tools.call("clipboard-get", """{"app":"Notes"}""")

        assertEquals(listOf(ClipboardGetRequest(app = "Notes")), tools.requests)
    }

    @Test
    fun `passes the app and text to clipboard-set`() {
        tools.call("clipboard-set", """{"app":"Notes","text":"hi"}""")

        assertEquals(listOf(ClipboardSetRequest(app = "Notes", text = "hi")), tools.requests)
    }

    @Test
    fun `requires the text for clipboard-set`() {
        val outcome = tools.call("clipboard-set", "{}")

        assertEquals("\"text\" is required.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects an empty text for clipboard-set`() {
        val outcome = tools.call("clipboard-set", """{"text":""}""")

        assertEquals("\"text\" must not be empty.", invalidMessageOf(outcome))
    }

    @Test
    fun `passes every argument through to paste`() {
        val arguments =
            """{"app":"Notes","window":"Main","text":"hi","into":"Search","contains":true,"index":1,"noRestore":true}"""

        tools.call("paste", arguments)

        val expected =
            PasteRequest(
                app = "Notes",
                window = "Main",
                text = "hi",
                into = "Search",
                contains = true,
                index = 1,
                noRestore = true,
            )
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `passes role and regex with the element to paste into`() {
        tools.call("paste", """{"text":"hi","into":"^Search","role":"text","regex":true}""")

        val expected = PasteRequest(text = "hi", into = "^Search", role = "text", regex = true)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `passes the tag to paste into`() {
        tools.call("paste", """{"text":"hi","intoTag":"search"}""")

        assertEquals(listOf(PasteRequest(text = "hi", intoTag = "search")), tools.requests)
    }

    @Test
    fun `reads an into mark for paste`() {
        tools.call("paste", """{"text":"hi","intoMark":3}""")

        assertEquals(listOf(PasteRequest(text = "hi", intoMark = 3)), tools.requests)
    }

    @Test
    fun `requires the text for paste`() {
        val outcome = tools.call("paste", """{"into":"Search"}""")

        assertEquals("\"text\" is required.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects an empty text for paste`() {
        val outcome = tools.call("paste", """{"text":""}""")

        assertEquals("\"text\" must not be empty.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects a no-restore that is not a boolean`() {
        val outcome = tools.call("paste", """{"text":"hi","noRestore":"yes"}""")

        assertEquals("\"noRestore\" must be a boolean.", invalidMessageOf(outcome))
    }
}
