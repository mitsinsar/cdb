@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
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

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `refuses a screenshot of a plain awt dialog off screen as a bad request`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = withAwtDialog(sample, cdbHome) { app -> app.client.send(Command.Screenshot(awtDialog)) }

        val error = errorOf(result) as? AgentError.BadRequest
        assertTrue(error?.message.orEmpty().startsWith("The window is a plain AWT window"), "Result: $result")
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
