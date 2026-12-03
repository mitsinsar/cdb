package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.Cdb
import com.mitsinsar.cdb.client.CdbException
import com.mitsinsar.cdb.client.ConnectOptions
import com.mitsinsar.cdb.client.Select
import com.mitsinsar.cdb.client.find
import com.mitsinsar.cdb.client.screenshot
import com.mitsinsar.cdb.client.tap
import com.mitsinsar.cdb.client.waitFor
import com.mitsinsar.cdb.client.windows
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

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
}
