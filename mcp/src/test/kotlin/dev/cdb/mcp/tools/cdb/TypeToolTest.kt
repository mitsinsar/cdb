package dev.cdb.mcp.tools.cdb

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
    fun `requires the text`() {
        val outcome = tools.call("type", """{"into":"Search"}""")

        assertEquals("\"text\" is required.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects an empty text`() {
        val outcome = tools.call("type", """{"text":""}""")

        assertEquals("\"text\" must not be empty.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects into and intoTag together`() {
        val outcome = tools.call("type", """{"text":"hi","into":"Search","intoTag":"search"}""")

        assertEquals("Give at most one of \"into\" and \"intoTag\".", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects contains without into`() {
        val outcome = tools.call("type", """{"text":"hi","intoTag":"search","contains":true}""")

        assertEquals("\"contains\" matches \"into\", so it needs \"into\".", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects index without an element`() {
        val outcome = tools.call("type", """{"text":"hi","index":0}""")

        assertEquals(
            "\"index\" picks among elements that match \"into\" or \"intoTag\", so it needs one of them.",
            invalidMessageOf(outcome),
        )
    }
}
