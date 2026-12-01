package dev.cdb.integration

import dev.cdb.cli.discovery.isProcessAlive
import dev.cdb.protocol.discovery.PortFileLocation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Files
import java.nio.file.Path

private const val CHECK_FAILED_EXIT_CODE = 1
private const val SLOW_EXIT_PROPERTY = "cdb.sample.slowExitMs"
private const val SLOW_EXIT_MS = "5000"
private const val SHORT_TIMEOUT = "500ms"

class CliQuitTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `quits an app by closing its window`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        SampleAppProcess.start(sample, cdbHome).use { app ->
            app.awaitReady()

            val result = runCli(cdbHome, listOf("quit"))

            assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
            assertFalse(isProcessAlive(app.portFile.pid))
            assertFalse(Files.exists(PortFileLocation.pathFor(cdbHome, app.portFile.pid)))
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `leaves an app that does not exit in time running`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val slowExit = SampleAppOptions(systemProperties = mapOf(SLOW_EXIT_PROPERTY to SLOW_EXIT_MS))
        SampleAppProcess.start(sample, cdbHome, slowExit).use { app ->
            app.awaitReady()

            val result = runCli(cdbHome, listOf("quit", "--timeout", SHORT_TIMEOUT))

            assertEquals(CHECK_FAILED_EXIT_CODE, result.statusCode, "Stderr: ${result.stderr}")
            assertTrue(result.stderr.contains("cdb kill"), "Stderr: ${result.stderr}")
            assertTrue(isProcessAlive(app.portFile.pid))
            runCli(cdbHome, listOf("kill", "--force"))
        }
    }
}
