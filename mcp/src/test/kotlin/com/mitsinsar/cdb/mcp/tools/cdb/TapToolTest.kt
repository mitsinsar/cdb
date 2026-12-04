package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.mcp.tools.ToolOutcome
import com.mitsinsar.cdb.protocol.request.TapTarget
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TapToolTest {
    private val tools = FakeCdbTools()

    @Test
    fun `leaves how the arguments combine to the cdb tools`() {
        tools.call("tap", """{"text":"OK","tag":"ok"}""")

        assertEquals(listOf(TapRequest(text = "OK", tag = "ok")), tools.requests)
    }

    @Test
    fun `returns invalid arguments from the cdb tools as invalid params`() {
        val message = "Give exactly one of \"text\", \"tag\" and \"at\"."
        val refusing = FakeCdbTools(ToolAnswer.InvalidArguments(message))

        val outcome = refusing.call("tap", """{"text":"OK","tag":"ok"}""")

        assertEquals(ToolOutcome.InvalidArguments(message), outcome)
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
    fun `passes role and regex to the tap request`() {
        tools.call("tap", """{"text":"^Save","role":"push button","regex":true}""")

        val expected = TapRequest(text = "^Save", role = "push button", regex = true)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads a mark`() {
        tools.call("tap", """{"mark":12}""")

        assertEquals(listOf(TapRequest(mark = 12)), tools.requests)
    }

    @Test
    fun `rejects a mark of zero`() {
        val outcome = tools.call("tap", """{"mark":0}""")

        assertEquals("\"mark\" must be an integer of at least 1.", invalidMessageOf(outcome))
    }

    @Test
    fun `names the field when an argument has the wrong type`() {
        val outcome = tools.call("tap", """{"text":5}""")

        assertEquals("\"text\" must be a string.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects a regex that is not a boolean`() {
        val outcome = tools.call("tap", """{"text":"OK","regex":"yes"}""")

        assertEquals("\"regex\" must be a boolean.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects a negative index`() {
        val outcome = tools.call("tap", """{"text":"OK","index":-1}""")

        assertEquals("\"index\" must be an integer of at least 0.", invalidMessageOf(outcome))
    }

    @Test
    fun `says an index is too large when it does not fit an int`() {
        val outcome = tools.call("tap", """{"text":"OK","index":3000000000}""")

        assertEquals("\"index\" must be at most 2147483647.", invalidMessageOf(outcome))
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

    @Test
    fun `reads how long to wait for the element`() {
        tools.call("tap", """{"text":"OK","waitMs":5000}""")

        assertEquals(listOf(TapRequest(text = "OK", waitMs = 5_000)), tools.requests)
    }

    @Test
    fun `reads a wait of zero`() {
        tools.call("tap", """{"text":"OK","waitMs":0}""")

        assertEquals(listOf(TapRequest(text = "OK", waitMs = 0)), tools.requests)
    }

    @Test
    fun `refuses waitMs above 60000`() {
        val outcome = tools.call("tap", """{"text":"OK","waitMs":60001}""")

        assertEquals("\"waitMs\" must be an integer from 0 to 60000.", invalidMessageOf(outcome))
    }
}
