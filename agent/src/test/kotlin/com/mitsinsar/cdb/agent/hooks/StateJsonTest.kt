package com.mitsinsar.cdb.agent.hooks

import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNull
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.response.StateFailure
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.math.BigInteger
import java.nio.file.Paths
import java.util.Optional

private const val TWO_TO_THE_FIFTY_THIRD = 9_007_199_254_740_992L
private const val SMALL_LIMIT = 3

class StateJsonTest {
    private enum class Page { SETTINGS }

    private data class Account(
        val name: String,
    )

    private fun converted(value: Any?): StateJson = stateJsonOf(value, STATE_LIMITS)

    private fun json(value: JsonValue): StateJson = StateJson.Converted(value)

    private val smallLimits = StateLimits(maxValues = SMALL_LIMIT, maxDepth = SMALL_LIMIT, maxCharacters = SMALL_LIMIT)

    @Test
    fun `sends null as null`() {
        assertEquals(json(JsonNull), converted(null))
    }

    @Test
    fun `sends a boolean as a boolean`() {
        assertEquals(json(JsonBoolean(true)), converted(true))
    }

    @Test
    fun `sends a long within two to the fifty-third as a number`() {
        assertEquals(json(JsonNumber(TWO_TO_THE_FIFTY_THIRD.toDouble())), converted(TWO_TO_THE_FIFTY_THIRD))
    }

    @Test
    fun `sends a long beyond two to the fifty-third as its digits`() {
        val beyond = TWO_TO_THE_FIFTY_THIRD + 1

        assertEquals(json(JsonString("9007199254740993")), converted(beyond))
    }

    @Test
    fun `sends a big integer beyond two to the fifty-third as its digits`() {
        val beyond = BigInteger.valueOf(TWO_TO_THE_FIFTY_THIRD).negate().subtract(BigInteger.ONE)

        assertEquals(json(JsonString("-9007199254740993")), converted(beyond))
    }

    @Test
    fun `sends nan as a string`() {
        assertEquals(json(JsonString("NaN")), converted(Double.NaN))
    }

    @Test
    fun `sends negative infinity as a string`() {
        assertEquals(json(JsonString("-Infinity")), converted(Float.NEGATIVE_INFINITY))
    }

    @Test
    fun `sends a char as a string`() {
        assertEquals(json(JsonString("x")), converted('x'))
    }

    @Test
    fun `sends an enum by its name`() {
        assertEquals(json(JsonString("SETTINGS")), converted(Page.SETTINGS))
    }

    @Test
    fun `sends an empty optional as null`() {
        assertEquals(json(JsonNull), converted(Optional.empty<String>()))
    }

    @Test
    fun `sends a present optional as its value`() {
        assertEquals(json(JsonString("home")), converted(Optional.of("home")))
    }

    @Test
    fun `sends a path as its text`() {
        val path = Paths.get("/tmp/notes")

        assertEquals(json(JsonString(path.toString())), converted(path))
    }

    @Test
    fun `keeps a map's order with string keys`() {
        val value = linkedMapOf<Any?, Any?>(2 to "two", null to "none", "a" to listOf(true))

        val expected =
            JsonObject(
                linkedMapOf(
                    "2" to JsonString("two"),
                    "null" to JsonString("none"),
                    "a" to JsonArray(listOf(JsonBoolean(true))),
                ),
            )
        val keys = ((converted(value) as StateJson.Converted).json as JsonObject).fields.keys
        assertEquals(json(expected), converted(value))
        assertEquals(listOf("2", "null", "a"), keys.toList())
    }

    @Test
    fun `keeps the later value of keys equal as text`() {
        val value = linkedMapOf<Any, Any>(1 to "number", "1" to "text")

        assertEquals(json(JsonObject(mapOf("1" to JsonString("text")))), converted(value))
    }

    @Test
    fun `sends a primitive array as an array`() {
        val expected = JsonArray(listOf(JsonNumber(1.0), JsonNumber(2.0)))

        assertEquals(json(expected), converted(intArrayOf(1, 2)))
    }

    @Test
    fun `sends an object array as an array`() {
        assertEquals(json(JsonArray(listOf(JsonString("a"), JsonNull))), converted(arrayOf("a", null)))
    }

    @Test
    fun `sends an unknown object as its toString`() {
        assertEquals(json(JsonString("Account(name=Ana)")), converted(Account("Ana")))
    }

    @Test
    fun `reports too large past ten thousand values`() {
        val value = List(STATE_LIMITS.maxValues) { index -> index }

        assertEquals(StateJson.OverLimit(StateFailure.TooLarge(STATE_LIMITS.maxValues)), converted(value))
    }

    @Test
    fun `reports too deep past thirty-two levels`() {
        val value = (1..STATE_LIMITS.maxDepth + 1).fold<Int, Any>("leaf") { inner, _ -> listOf(inner) }

        assertEquals(StateJson.OverLimit(StateFailure.TooDeep(STATE_LIMITS.maxDepth)), converted(value))
    }

    @Test
    fun `reports a cycle as too deep`() {
        val value = mutableListOf<Any>()
        value.add(value)

        assertEquals(StateJson.OverLimit(StateFailure.TooDeep(STATE_LIMITS.maxDepth)), converted(value))
    }

    @Test
    fun `reports too long past a million characters`() {
        val value = mapOf("k" to "v".repeat(STATE_LIMITS.maxCharacters))

        assertEquals(StateJson.OverLimit(StateFailure.TooLong(STATE_LIMITS.maxCharacters)), converted(value))
    }

    @Test
    fun `stops reading an endless iterable at the value limit`() {
        val endless = Iterable { generateSequence(0) { count -> count + 1 }.iterator() }

        assertEquals(StateJson.OverLimit(StateFailure.TooLarge(SMALL_LIMIT)), stateJsonOf(endless, smallLimits))
    }

    @Test
    fun `accepts exactly the limit`() {
        val atEveryLimit = listOf(listOf(listOf("abc")))
        val limits = StateLimits(maxValues = 4, maxDepth = 3, maxCharacters = 3)

        val expected = JsonArray(listOf(JsonArray(listOf(JsonArray(listOf(JsonString("abc")))))))
        assertEquals(json(expected), stateJsonOf(atEveryLimit, limits))
    }
}
