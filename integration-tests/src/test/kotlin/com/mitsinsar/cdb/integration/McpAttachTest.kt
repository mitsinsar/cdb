package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val INCREMENT_BUTTON_NAME = "Increment"
private const val SAMPLE_APP_NAME = "SampleAppKt"

class McpAttachTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `attaches to a running app over mcp and drives it`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            PlainSampleApp.start(sample, cdbHome).use { app ->
                app.awaitReady()
                McpProcess.start(cdbHome).use { mcp ->
                    mcp.request("initialize", INITIALIZE_PARAMS)
                    val arguments = """{"app":"${app.pid}","timeoutMs":$ATTACH_TIMEOUT_MS}"""

                    val attached = succeeded(mcp.callTool("attach", arguments))

                    assertTrue(textOf(attached).contains("Attached to $SAMPLE_APP_NAME (pid ${app.pid})"))
                    val structured = attached.fields["structuredContent"] as JsonObject
                    assertEquals(JsonBoolean(false), structured.fields["alreadyAttached"], "Result: $attached")
                    assertTrue(awaitDumpContaining(mcp, INCREMENT_BUTTON_NAME))
                }
            }
        }
    }

    private fun awaitDumpContaining(
        mcp: McpProcess,
        text: String,
    ): Boolean =
        awaitCondition(STARTUP_TIMEOUT_MS) {
            textOf(mcp.callTool("dump", """{"filter":"$text"}""")).contains("\"$text\"")
        }
}
