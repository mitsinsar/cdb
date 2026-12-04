package com.mitsinsar.cdb.mcp.tools.cdb

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TypeToolTest {
    private val tools = FakeCdbTools()

    @Test
    fun `passes every argument through`() {
        tools.call(
            "type",
            """{"app":"Notes","window":"Main","text":"hi","into":"Search","contains":true,"index":1,"clear":true}""",
        )

        val expected =
            TypeRequest(
                app = "Notes",
                window = "Main",
                text = "hi",
                into = "Search",
                contains = true,
                index = 1,
                clear = true,
            )
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `passes role and regex with the element to type into`() {
        tools.call("type", """{"text":"hi","into":"^Search","role":"text","regex":true}""")

        val expected = TypeRequest(text = "hi", into = "^Search", role = "text", regex = true)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads an into mark`() {
        tools.call("type", """{"text":"hi","intoMark":3}""")

        assertEquals(listOf(TypeRequest(text = "hi", intoMark = 3)), tools.requests)
    }

    @Test
    fun `requires the text`() {
        val outcome = tools.call("type", """{"into":"Search"}""")

        assertEquals("\"text\" is required.", invalidMessageOf(outcome))
    }

    @Test
    fun `accepts an empty text with clear`() {
        tools.call("type", """{"text":"","into":"Search","clear":true}""")

        assertEquals(listOf(TypeRequest(text = "", into = "Search", clear = true)), tools.requests)
    }

    @Test
    fun `refuses an empty text without clear`() {
        val outcome = tools.call("type", """{"text":""}""")

        assertEquals(
            "\"text\" must not be empty. To only clear a field, add \"clear\": true.",
            invalidMessageOf(outcome),
        )
    }

    @Test
    fun `reads how long to wait for the element to type into`() {
        tools.call("type", """{"text":"hi","into":"Search","waitMs":3000}""")

        assertEquals(listOf(TypeRequest(text = "hi", into = "Search", waitMs = 3_000)), tools.requests)
    }
}
