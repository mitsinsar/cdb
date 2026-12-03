package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.CdbException
import com.mitsinsar.cdb.client.Select
import com.mitsinsar.cdb.client.open
import com.mitsinsar.cdb.client.openLink
import com.mitsinsar.cdb.client.readState
import com.mitsinsar.cdb.client.readStates
import com.mitsinsar.cdb.client.routes
import com.mitsinsar.cdb.client.tap
import com.mitsinsar.cdb.client.waitFor
import com.mitsinsar.cdb.client.windows
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.AppState
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.StateFailure
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.net.URI
import java.nio.file.Path

private const val WINDOW_TIMEOUT_MS = 10_000L

class ClientLibraryHooksTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reads the counter before and after a tap through the library`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val values =
            withConnectedSample(sample, cdbHome) { app ->
                val before = app.readState("counter")
                app.tap("Increment")
                app.waitFor(Select.text("Count: 1"))
                listOf(before, app.readState("counter"))
            }

        val expected = listOf(AppState.Read("counter", JsonNumber(0.0)), AppState.Read("counter", JsonNumber(1.0)))
        assertEquals(expected, values)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reads every state through the library`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val names = withConnectedSample(sample, cdbHome) { app -> app.readStates().map(AppState::name) }

        assertEquals(listOf("counter", "dialogOpen", "lastLink"), names)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `throws refused with not found for a misspelled state`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val refusal =
            withConnectedSample(sample, cdbHome) { app ->
                assertThrows<CdbException.Refused> { app.readState("countr") }
            }

        val notFound = refusal.error as AgentError.NotFound
        assertEquals(listOf<Any>(MissingSubject.STATE, "counter"), listOf(notFound.subject, notFound.closest.first()))
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `opens the dialog through its route with the library`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val windowCount =
            withConnectedSample(sample, cdbHome) { app ->
                app.open("dialog")
                awaitValue(WINDOW_TIMEOUT_MS) { app.windows().size.takeIf { count -> count == 2 } }
            }

        assertEquals(2, windowCount)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `opens a link with the library and records it`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val lastLink =
            withConnectedSample(sample, cdbHome) { app ->
                app.openLink(URI(DIALOG_LINK))
                app.readState("lastLink")
            }

        assertEquals(AppState.Read("lastLink", JsonString(DIALOG_LINK)), lastLink)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `throws refused with hook failed for a handler that throws`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val refusal =
            withConnectedSample(SampleLaunch(sample, cdbHome, brokenHooks)) { app ->
                assertThrows<CdbException.Refused> { app.open("broken") }
            }

        val error = refusal.error as AgentError.HookFailed
        assertEquals(BROKEN_HOOK_MESSAGE, error.exception)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `throws refused with not found for a route the sample does not register`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val refusal =
            withConnectedSample(sample, cdbHome) { app ->
                assertThrows<CdbException.Refused> { app.open("nowhere") }
            }

        val notFound = refusal.error as AgentError.NotFound
        assertEquals(MissingSubject.ROUTE, notFound.subject)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reads a broken reader as a failed state through the library`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val states = withConnectedSample(SampleLaunch(sample, cdbHome, brokenHooks)) { app -> app.readStates() }

        assertTrue(AppState.Failed("broken", StateFailure.Threw(BROKEN_HOOK_MESSAGE)) in states, "States: $states")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `answers no states and no routes through the library when the app has no hooks`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (states, routes) =
            withConnectedSample(SampleLaunch(sample, cdbHome, noHooks)) { app -> app.readStates() to app.routes() }

        assertEquals(listOf(emptyList<AppState>(), emptyList<String>()), listOf(states, routes.routes))
    }
}
