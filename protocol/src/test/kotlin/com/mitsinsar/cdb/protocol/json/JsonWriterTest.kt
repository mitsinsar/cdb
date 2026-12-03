package com.mitsinsar.cdb.protocol.json

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class JsonWriterTest {
    @Test
    fun `round-trips strings with quotes backslashes newlines and emoji`() {
        val original = JsonString("say \"hi\"\\\n🙂 日本")

        val result = parseJson(original.toJsonText())

        assertEquals(JsonParseResult.Parsed(original), result)
    }

    @Test
    fun `writes integral numbers without a fraction`() {
        assertEquals("3", JsonNumber(3.0).toJsonText())
    }

    @Test
    fun `escapes control characters`() {
        assertEquals("\"\\u0001\\t\"", JsonString("\u0001\t").toJsonText())
    }

    @Test
    fun `writes null when a number is not finite`() {
        assertEquals("null", JsonNumber(Double.NaN).toJsonText())
    }
}
