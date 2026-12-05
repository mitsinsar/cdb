@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.discovery.isProcessAlive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path
import java.util.concurrent.TimeUnit

private const val CHECK_FAILED_EXIT_CODE = 1
private const val KEEP_RUNNING_PROPERTY = "cdb.sample.keepRunningWithoutWindow"
private const val ANSWER_DEADLINE_MS = 5_000L
private const val EXIT_TIMEOUT_MS = 10_000L
private const val MILLIS_PER_NANO = 1_000_000L

class QuitKeptRunningTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports an app that keeps running after its windows close`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        SampleAppProcess.start(sample, cdbHome, keepsRunning).use { app ->
            app.awaitReady()
            val started = System.nanoTime()

            val result = runCli(cdbHome, listOf("quit", "--json"))

            val elapsedMs = (System.nanoTime() - started) / MILLIS_PER_NANO
            assertEquals(CHECK_FAILED_EXIT_CODE, result.statusCode, "Stderr: ${result.stderr}")
            assertTrue(result.stdout.contains("\"keptRunning\":true"), "Stdout: ${result.stdout}")
            assertTrue(elapsedMs < ANSWER_DEADLINE_MS, "Answered after $elapsedMs ms")
            assertTrue(isProcessAlive(app.portFile.pid))
            forceStop(app.portFile.pid)
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `stops an app that keeps running when forced`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        SampleAppProcess.start(sample, cdbHome, keepsRunning).use { app ->
            app.awaitReady()

            val result = runCli(cdbHome, listOf("quit", "--force", "--json"))

            assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
            assertTrue(result.stdout.contains("\"forced\":true"), "Stdout: ${result.stdout}")
            assertFalse(isProcessAlive(app.portFile.pid))
        }
    }

    private val keepsRunning = SampleAppOptions(systemProperties = mapOf(KEEP_RUNNING_PROPERTY to "true"))

    private fun forceStop(pid: Long) {
        ProcessHandle.of(pid).ifPresent { process ->
            process.destroyForcibly()
            process.onExit().get(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        }
    }
}
