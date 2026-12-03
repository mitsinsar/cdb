package dev.cdb.integration

import dev.cdb.client.Cdb
import dev.cdb.client.CdbApp
import dev.cdb.client.CdbException
import dev.cdb.client.ConnectOptions
import dev.cdb.client.Select
import dev.cdb.client.find
import dev.cdb.client.open
import dev.cdb.client.openLink
import dev.cdb.client.readState
import dev.cdb.client.readStates
import dev.cdb.client.screenshot
import dev.cdb.client.tap
import dev.cdb.client.waitFor
import dev.cdb.client.windows
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.AppState
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.net.URI
import java.nio.file.Path
import java.time.Duration

private val CONNECT_TIMEOUT: Duration = Duration.ofSeconds(30)
private const val WINDOW_TIMEOUT_MS = 10_000L
private val PNG_SIGNATURE = listOf(0x89, 0x50, 0x4E, 0x47).map(Int::toByte)

class ClientLibraryTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `taps and waits through the library`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val node =
            withConnectedSample(sample, cdbHome) { app ->
                app.tap(Select.text("Increment"))
                app.waitFor(Select.text("Count: 1"))
            }

        assertEquals("Count: 1", node.name)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `takes a png screenshot through the library`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val png = withConnectedSample(sample, cdbHome) { app -> app.screenshot() }

        assertEquals(PNG_SIGNATURE, png.take(PNG_SIGNATURE.size))
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists the windows through the library`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val windows = withConnectedSample(sample, cdbHome) { app -> app.windows() }

        assertEquals(1, windows.size, "Windows: $windows")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `finds no elements through the library when none matches`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val nodes = withConnectedSample(sample, cdbHome) { app -> app.find(Select.text("No such element")) }

        assertEquals(emptyList<UiNode>(), nodes)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `throws refused with the closest matches for a missing element`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (refusal, appName) =
            withConnectedSample(sample, cdbHome) { app ->
                assertThrows<CdbException.Refused> { app.tap("Incremnt") } to app.name
            }

        val notFound = refusal.error as AgentError.NotFound
        assertTrue("Increment" in notFound.closest, "Closest: ${notFound.closest}")
        assertTrue(refusal.message.orEmpty().contains(appName), "Message: ${refusal.message}")
    }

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

    @Test
    fun `throws no app for an app that is not running`(
        @TempDir cdbHome: Path,
    ) {
        assertThrows<CdbException.NoApp> { Cdb.connect("Nope", ConnectOptions().withHome(cdbHome)) }
    }

    private fun <T> withConnectedSample(
        sample: SampleAppBuild,
        cdbHome: Path,
        use: (CdbApp) -> T,
    ): T = withConnectedSample(SampleLaunch(sample, cdbHome), use)

    private fun <T> withConnectedSample(
        launch: SampleLaunch,
        use: (CdbApp) -> T,
    ): T =
        withHookedSample(launch) { process ->
            val options = ConnectOptions().withHome(launch.cdbHome).withTimeout(CONNECT_TIMEOUT)
            use(Cdb.connect(process.portFile.pid.toString(), options))
        }
}
