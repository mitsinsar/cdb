@file:OptIn(InternalCdbApi::class)

package dev.cdb.integration

import dev.cdb.client.InternalCdbApi
import dev.cdb.client.discovery.isProcessAlive
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val READY_LINE = "cdb-sample: ready"

class McpLifecycleTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reads logs restarts and quits a launched sample`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            val first = launchSample(cdbHome, sample)
            McpProcess.start(cdbHome).use { mcp ->
                mcp.request("initialize", INITIALIZE_PARAMS)

                assertTrue(awaitCondition(STARTUP_TIMEOUT_MS) { textOf(mcp.callTool("logs")).contains(READY_LINE) })
                val restarted = succeeded(mcp.callTool("restart"))
                val second = pidOf(restarted)
                assertNotEquals(first.pid, second)
                assertFalse(isProcessAlive(first.pid))
                succeeded(mcp.callTool("quit"))

                assertFalse(isProcessAlive(second))
            }
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `answers the source of the logs`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            launchSample(cdbHome, sample)
            McpProcess.start(cdbHome).use { mcp ->
                mcp.request("initialize", INITIALIZE_PARAMS)

                val logs = succeeded(mcp.callTool("logs"))

                val structured = logs.fields["structuredContent"] as JsonObject
                assertEquals(JsonString("launchLog"), structured.fields["source"])
            }
        }
    }

    private fun pidOf(result: JsonObject): Long = numberOf(result.fields["structuredContent"] as JsonObject, "pid")
}
