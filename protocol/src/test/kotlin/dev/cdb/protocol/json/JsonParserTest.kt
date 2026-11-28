package dev.cdb.protocol.json

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class JsonParserTest {
    @Test
    fun `parses nested objects arrays and literals`() {
        val result = parseJson("""{"a":[1,true,null,"x"]}""")

        val expected =
            JsonObject(
                mapOf(
                    "a" to JsonArray(listOf(JsonNumber(1.0), JsonBoolean(true), JsonNull, JsonString("x"))),
                ),
            )
        assertEquals(JsonParseResult.Parsed(expected), result)
    }

    @Test
    fun `decodes unicode escapes including surrogate pairs`() {
        val result = parseJson("\"\\ud83d\\ude42\"")

        assertEquals(JsonParseResult.Parsed(JsonString("🙂")), result)
    }

    @Test
    fun `reports offset when input is truncated`() {
        val result = parseJson("""{"a":""")

        assertEquals(5, (result as JsonParseResult.Invalid).offset)
    }

    @Test
    fun `rejects trailing content after the value`() {
        val result = parseJson("{} x")

        assertTrue(result is JsonParseResult.Invalid)
    }
}
