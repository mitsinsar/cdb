package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNull
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HookResultCodecTest {
    private fun assertRoundTrips(result: CommandResult) {
        val response = Response(id = 3L, outcome = Response.Outcome.Success(result))

        assertEquals(DecodeResult.Decoded(response), ResponseCodec.decode(ResponseCodec.encode(response)))
    }

    @Test
    fun `round-trips states with every json kind as a value`() {
        val items = JsonArray(listOf(JsonNumber(1.0), JsonString("two")))
        val nested = JsonObject(mapOf("items" to items, "empty" to JsonNull))
        val states =
            listOf(
                AppState.Read("object", nested),
                AppState.Read("array", JsonArray(listOf(JsonBoolean(true), JsonNull))),
                AppState.Read("string", JsonString("settings")),
                AppState.Read("number", JsonNumber(2.5)),
                AppState.Read("boolean", JsonBoolean(false)),
                AppState.Read("null", JsonNull),
            )

        assertRoundTrips(CommandResult.States(states, hasHooks = true))
    }

    @Test
    fun `round-trips a failed state of each failure kind`() {
        val failures =
            listOf(
                StateFailure.Threw("java.lang.IllegalStateException: broken on purpose"),
                StateFailure.TimedOut(timeoutMs = 5_000L),
                StateFailure.TooLarge(maxValues = 10_000),
                StateFailure.TooDeep(maxDepth = 32),
                StateFailure.TooLong(maxCharacters = 1_000_000),
            )
        val states = failures.mapIndexed { index, failure -> AppState.Failed("state$index", failure) }

        assertRoundTrips(CommandResult.States(states, hasHooks = true))
    }

    @Test
    fun `reads hasHooks false`() {
        val decoded = CommandResultCodec.decode("""{"kind":"states","states":[],"hasHooks":false}""")

        assertEquals(DecodeResult.Decoded(CommandResult.States(emptyList(), hasHooks = false)), decoded)
    }

    @Test
    fun `round-trips the route list`() {
        assertRoundTrips(CommandResult.Routes(listOf("dialog", "settings"), handlesLinks = true, hasHooks = true))
    }

    @Test
    fun `round-trips opened`() {
        assertRoundTrips(CommandResult.Opened)
    }
}
