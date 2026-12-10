@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.discovery.isProcessAlive
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val GRADLE_READY_TIMEOUT_MS = 100_000L
private const val SAMPLE_APP_NAME = "SampleAppKt"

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

    @Test
    fun `launches the sample through gradle`(
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            McpProcess.start(cdbHome).use { mcp ->
                mcp.request("initialize", INITIALIZE_PARAMS)

                val launched = succeeded(mcp.callTool("launch", gradleLaunchArguments()))

                val structured = launched.fields["structuredContent"] as JsonObject
                assertEquals(JsonString(SAMPLE_APP_NAME), structured.fields["name"])
                assertEquals(listOf(pidOf(launched)), liveApps(cdbHome).map { app -> app.pid })
            }
        }
    }

    @Test
    fun `launches a bundle`(
        @TempDir apps: Path,
        @TempDir cdbHome: Path,
    ) {
        val bundle = TestBundle.write(apps, availableSampleApps().first())
        val javaHome = System.getProperty("java.home")

        withLaunchCleanup(cdbHome) {
            McpProcess.start(cdbHome).use { mcp ->
                mcp.request("initialize", INITIALIZE_PARAMS)

                val launched =
                    succeeded(
                        mcp.callTool(
                            "launch",
                            """{"bundle":${jsonTextOf(bundle)},"env":{"JAVA_HOME":${jsonTextOf(javaHome)}}}""",
                        ),
                    )

                val structured = launched.fields["structuredContent"] as JsonObject
                assertEquals(JsonString(TEST_BUNDLE_NAME), structured.fields["name"])
                assertEquals(listOf(pidOf(launched)), liveApps(cdbHome).map { app -> app.pid })
            }
        }
    }

    private fun gradleLaunchArguments(): String {
        val jvmArgs = hiddenSampleJvmArguments.joinToString(",") { argument -> "\"$argument\"" }
        val folder = repositoryRoot.resolve(NEWEST_SAMPLE_FOLDER)
        return """{"gradle":true,"cwd":${jsonTextOf(folder)},"gradleArgs":["--offline","--no-daemon"],""" +
            """"jvmArgs":[$jvmArgs],"timeoutMs":$GRADLE_READY_TIMEOUT_MS}"""
    }

    private fun pidOf(result: JsonObject): Long = numberOf(result.fields["structuredContent"] as JsonObject, "pid")
}
