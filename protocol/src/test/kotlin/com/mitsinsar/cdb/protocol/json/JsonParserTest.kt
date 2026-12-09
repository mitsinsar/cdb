package com.mitsinsar.cdb.protocol.json

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.atomic.AtomicReference

private const val SMALL_THREAD_STACK_BYTES = 256L * 1_024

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

    @Test
    fun `rejects nesting deeper than the limit`() {
        val text = "[".repeat(MAX_NESTING_DEPTH + 1) + "]".repeat(MAX_NESTING_DEPTH + 1)

        assertTrue(parseJson(text) is JsonParseResult.Invalid)
    }

    @Test
    fun `rejects very deep nesting without overflowing the stack`() {
        assertTrue(parseJson("[".repeat(100_000)) is JsonParseResult.Invalid)
    }

    @Test
    fun `parses nesting at the limit`() {
        val text = "[".repeat(MAX_NESTING_DEPTH) + "]".repeat(MAX_NESTING_DEPTH)

        assertTrue(parseJson(text) is JsonParseResult.Parsed)
    }

    @Test
    fun `parses nesting at the limit on a small thread stack`() {
        val text = "[".repeat(MAX_NESTING_DEPTH) + "]".repeat(MAX_NESTING_DEPTH)

        val result = parseOnThread(text, SMALL_THREAD_STACK_BYTES)

        assertTrue(result is JsonParseResult.Parsed, "Result: $result")
    }

    private fun parseOnThread(
        text: String,
        stackBytes: Long,
    ): Any? {
        val result = AtomicReference<Any?>()
        val parse = { result.set(runCatching { parseJson(text) }.getOrElse { error -> error }) }
        val thread = Thread(null, parse, "parser", stackBytes)
        thread.start()
        thread.join()
        return result.get()
    }
}
