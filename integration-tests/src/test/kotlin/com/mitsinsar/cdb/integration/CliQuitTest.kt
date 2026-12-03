@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.discovery.isProcessAlive
import com.mitsinsar.cdb.protocol.discovery.PortFileLocation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

private const val CHECK_FAILED_EXIT_CODE = 1
private const val SLOW_EXIT_PROPERTY = "cdb.sample.slowExitMs"
private const val SLOW_EXIT_MS = "5000"
private const val SHORT_TIMEOUT = "500ms"
private const val IGNORE_CLOSE_PROPERTY = "cdb.sample.ignoreClose"
private const val EXIT_TIMEOUT_MS = 10_000L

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
            forceStop(app.portFile.pid)
            assertFalse(isProcessAlive(app.portFile.pid))
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `leaves an app that ignores the close request running`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val ignoringClose = SampleAppOptions(systemProperties = mapOf(IGNORE_CLOSE_PROPERTY to "true"))
        SampleAppProcess.start(sample, cdbHome, ignoringClose).use { app ->
            app.awaitReady()

            val result = runCli(cdbHome, listOf("quit", "--timeout", SHORT_TIMEOUT))

            assertEquals(CHECK_FAILED_EXIT_CODE, result.statusCode, "Stderr: ${result.stderr}")
            assertTrue(result.stderr.contains("cdb kill"), "Stderr: ${result.stderr}")
            assertTrue(isProcessAlive(app.portFile.pid))
        }
    }

    private fun forceStop(pid: Long) {
        ProcessHandle.of(pid).ifPresent { process ->
            process.destroyForcibly()
            process.onExit().get(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        }
    }
}
