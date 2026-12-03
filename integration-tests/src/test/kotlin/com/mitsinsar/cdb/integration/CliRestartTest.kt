@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.discovery.isProcessAlive
import com.mitsinsar.cdb.protocol.json.JsonString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Files
import java.nio.file.Path

private const val BAD_USAGE_EXIT_CODE = 2
private const val INCREMENT_BUTTON_NAME = "Increment"

class CliRestartTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `restarts a launched app`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            val first = launchSample(cdbHome, sample)

            val result = runCli(cdbHome, listOf("restart", "--json"))

            assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
            val second = launchedSampleOf(result)
            assertNotEquals(first.pid, second.pid)
            assertTrue(isProcessAlive(second.pid))
            assertTrue(awaitCondition(STARTUP_TIMEOUT_MS) { dumpShowsIncrement(cdbHome) })
            assertFalse(Files.exists(recordOf(cdbHome, first)))
            assertTrue(Files.exists(recordOf(cdbHome, second)))
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `refuses to restart an attached app`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            PlainSampleApp.start(sample, cdbHome).use { app ->
                app.awaitReady()
                val agentJar = System.getProperty("cdb.agentJar")
                runCli(cdbHome, listOf("attach", app.pid.toString(), "--agent", agentJar))

                val result = runCli(cdbHome, listOf("restart", "-a", app.pid.toString()))

                assertEquals(BAD_USAGE_EXIT_CODE, result.statusCode, "Stderr: ${result.stderr}")
                assertTrue(isProcessAlive(app.pid))
            }
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `starts a killed app again`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            val first = launchSample(cdbHome, sample)
            runCli(cdbHome, listOf("kill", "--force"))

            val result = runCli(cdbHome, listOf("restart", "-a", first.name, "--json"))

            assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
            val second = launchedSampleOf(result)
            assertNotEquals(first.pid, second.pid)
            assertTrue(isProcessAlive(second.pid))
            assertEquals(JsonString("not_running"), parseObject(result.stdout.trim()).fields["stopped"])
        }
    }

    private fun dumpShowsIncrement(cdbHome: Path): Boolean =
        runCli(cdbHome, listOf("dump", "--compact")).stdout.contains(INCREMENT_BUTTON_NAME)

    private fun recordOf(
        cdbHome: Path,
        launched: LaunchedSample,
    ): Path = cdbHome.resolve("launches").resolve("${launched.launchId}.json")
}
