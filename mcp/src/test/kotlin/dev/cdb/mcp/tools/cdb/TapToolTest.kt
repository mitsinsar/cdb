package dev.cdb.mcp.tools.cdb

import dev.cdb.protocol.request.TapTarget
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TapToolTest {
    private val tools = FakeCdbTools()

    @Test
    fun `requires exactly one of text tag and at for tap`() {
        val outcome = tools.call("tap", """{"text":"OK","tag":"ok"}""")

        assertEquals("Give exactly one of \"text\", \"tag\" and \"at\".", invalidMessageOf(outcome))
        assertTrue(tools.requests.isEmpty())
    }

    @Test
    fun `requires a target when none is given`() {
        val outcome = tools.call("tap")

        assertEquals("Give exactly one of \"text\", \"tag\" and \"at\".", invalidMessageOf(outcome))
    }

    @Test
    fun `passes app and window through`() {
        tools.call("tap", """{"app":"Notes","window":"Main","text":"OK"}""")

        val expected = TapRequest(app = "Notes", window = "Main", text = "OK")
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads a window index given as an integer`() {
        tools.call("tap", """{"window":1,"text":"OK"}""")

        assertEquals(listOf(TapRequest(window = "1", text = "OK")), tools.requests)
    }

    @Test
    fun `reads at as a point`() {
        tools.call("tap", """{"at":{"x":12.5,"y":40}}""")

        assertEquals(listOf(TapRequest(at = TapTarget.At(12.5, 40.0))), tools.requests)
    }

    @Test
    fun `passes contains and index with a text`() {
        tools.call("tap", """{"text":"Save","contains":true,"index":2}""")

        assertEquals(listOf(TapRequest(text = "Save", contains = true, index = 2)), tools.requests)
    }

    @Test
    fun `rejects contains without a text`() {
        val outcome = tools.call("tap", """{"tag":"save","contains":true}""")

        assertEquals("\"contains\" matches \"text\", so it needs \"text\".", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects index with at`() {
        val outcome = tools.call("tap", """{"at":{"x":1,"y":2},"index":0}""")

        assertEquals(
            "\"index\" picks among matching elements, so it does not go with \"at\".",
            invalidMessageOf(outcome),
        )
    }

    @Test
    fun `names the field when an argument has the wrong type`() {
        val outcome = tools.call("tap", """{"text":5}""")

        assertEquals("\"text\" must be a string.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects a negative index`() {
        val outcome = tools.call("tap", """{"text":"OK","index":-1}""")

        assertEquals("\"index\" must be an integer of at least 0.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects a point without y`() {
        val outcome = tools.call("tap", """{"at":{"x":1}}""")

        assertEquals("\"at\" must be an object with numbers x and y.", invalidMessageOf(outcome))
    }

    @Test
    fun `treats a null argument as absent`() {
        tools.call("tap", """{"text":"OK","tag":null}""")

        assertEquals(listOf(TapRequest(text = "OK")), tools.requests)
    }

    @Test
    fun `ignores an unknown argument`() {
        tools.call("tap", """{"text":"OK","reason":"the model added this"}""")

        assertEquals(listOf(TapRequest(text = "OK")), tools.requests)
    }
}
