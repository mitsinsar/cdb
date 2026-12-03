package com.mitsinsar.cdb.cli.state

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonNull
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.StateSelection
import com.mitsinsar.cdb.protocol.response.AppState
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.StateFailure
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val APP = "MyApp (pid 4812)"

class StatePrinterTest {
    @Test
    fun `words every failure ending`() {
        val failures =
            listOf(
                StateFailure.Threw("java.lang.IllegalStateException: no"),
                StateFailure.TimedOut(5_000L),
                StateFailure.TooLarge(10_000),
                StateFailure.TooDeep(32),
                StateFailure.TooLong(1_000_000),
            )

        val endings = failures.map(StateFailureText::ending)

        val expected =
            listOf(
                "its reader threw java.lang.IllegalStateException: no",
                "the app's UI thread did not answer within 5000 ms",
                "it has more than 10000 values",
                "it is nested deeper than 32 levels",
                "its text is longer than 1000000 characters in all",
            )
        assertEquals(expected, endings)
    }

    @Test
    fun `prints a value as compact json`() {
        val value = JsonObject(mapOf("tabs" to JsonArray(listOf(JsonString("a"), JsonNull))))
        val result = CommandResult.States(listOf(AppState.Read("page", value)), hasHooks = true)

        val printout = statePrintout(result, StateSelection.Named("page"), APP)

        assertEquals(StatePrintout(listOf(value.toJsonText()), emptyList(), ExitCode.DONE), printout)
    }

    @Test
    fun `says the app registers no state when it has hooks but no states`() {
        val result = CommandResult.States(emptyList(), hasHooks = true)

        val printout = statePrintout(result, StateSelection.All, APP)

        assertEquals(listOf(StateText.noState(APP)), printout.stderr)
    }

    @Test
    fun `writes has hooks in the json`() {
        val result = CommandResult.States(listOf(AppState.Read("counter", JsonNumber(0.0))), hasHooks = true)

        assertEquals("""{"states":[{"name":"counter","value":0}],"hasHooks":true}""", stateJson(result).toJsonText())
    }
}
