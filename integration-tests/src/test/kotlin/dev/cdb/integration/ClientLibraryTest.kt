package dev.cdb.integration

import dev.cdb.client.Cdb
import dev.cdb.client.CdbApp
import dev.cdb.client.CdbException
import dev.cdb.client.ConnectOptions
import dev.cdb.client.Select
import dev.cdb.client.find
import dev.cdb.client.screenshot
import dev.cdb.client.tap
import dev.cdb.client.waitFor
import dev.cdb.client.windows
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path
import java.time.Duration

private val CONNECT_TIMEOUT: Duration = Duration.ofSeconds(30)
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
    ): T =
        SampleAppProcess.start(sample, cdbHome).use { process ->
            process.awaitReady()
            val options = ConnectOptions().withHome(cdbHome).withTimeout(CONNECT_TIMEOUT)
            use(Cdb.connect(process.portFile.pid.toString(), options))
        }
}
