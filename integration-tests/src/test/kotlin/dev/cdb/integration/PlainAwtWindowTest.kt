@file:OptIn(InternalCdbApi::class)

package dev.cdb.integration

import dev.cdb.client.InternalCdbApi
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val AWT_DIALOG_PROPERTY = "cdb.sample.awtDialog"
private val awtDialog = WindowSelector.ByTitle("AWT dialog")

class PlainAwtWindowTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports test tags as available when the first window read has no compose content`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = withAwtDialog(sample, cdbHome) { app -> successOf(app.client.send(Command.Dump(awtDialog))) }

        assertEquals(true, (result as? CommandResult.TreeResult)?.hasTestTags, "Result: $result")
    }

    private fun <T> withAwtDialog(
        sample: SampleAppBuild,
        cdbHome: Path,
        action: (SampleAppProcess) -> T,
    ): T {
        val options = SampleAppOptions(systemProperties = mapOf(AWT_DIALOG_PROPERTY to "true"))
        return SampleAppProcess.start(sample, cdbHome, options).use { app ->
            app.awaitReady()
            action(app)
        }
    }
}
