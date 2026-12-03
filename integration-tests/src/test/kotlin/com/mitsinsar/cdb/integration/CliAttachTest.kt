@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.discovery.isProcessAlive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val NO_APP_EXIT_CODE = 3
private const val DYNAMIC_LOADING_MINIMUM_JAVA = 21
private const val INCREMENT_BUTTON_NAME = "Increment"
private const val SAMPLE_APP_NAME = "SampleAppKt"
private const val DYNAMIC_LOADING_OFF = "-XX:-EnableDynamicAgentLoading"
private const val DYNAMIC_LOADING_ON = "-XX:+EnableDynamicAgentLoading"

class CliAttachTest {
    private val agentJar = System.getProperty("cdb.agentJar")
    private val attachTimeout = "${ATTACH_TIMEOUT_MS}ms"

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `attaches to a running app by pid and drives it`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            PlainSampleApp.start(sample, cdbHome).use { app ->
                app.awaitReady()

                val result = attach(cdbHome, app.pid)

                assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
                assertTrue(result.stdout.contains("\"name\":\"$SAMPLE_APP_NAME\""), "Stdout: ${result.stdout}")
                assertTrue(result.stdout.contains("\"pid\":${app.pid}"), "Stdout: ${result.stdout}")
                assertTrue(result.stdout.contains("\"alreadyAttached\":false"), "Stdout: ${result.stdout}")
                assertTrue(awaitDumpContaining(cdbHome, INCREMENT_BUTTON_NAME))
            }
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports an app that already has the agent`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            PlainSampleApp.start(sample, cdbHome).use { app ->
                app.awaitReady()
                assertEquals(0, attach(cdbHome, app.pid).statusCode)

                val result = attach(cdbHome, app.pid)

                assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
                assertTrue(result.stdout.contains("\"alreadyAttached\":true"), "Stdout: ${result.stdout}")
            }
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `stops an attached app with kill`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            PlainSampleApp.start(sample, cdbHome).use { app ->
                app.awaitReady()
                assertEquals(0, attach(cdbHome, app.pid).statusCode)
                assertTrue(liveApps(cdbHome).single { portFile -> portFile.pid == app.pid }.isAttached)

                val result = runCli(cdbHome, listOf("kill", "-a", app.pid.toString()))

                assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
                assertFalse(isProcessAlive(app.pid))
            }
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `refuses an app that disallows dynamic agents`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        assumeTrue(Runtime.version().feature() >= DYNAMIC_LOADING_MINIMUM_JAVA)
        withLaunchCleanup(cdbHome) {
            PlainSampleApp.start(sample, cdbHome, listOf(DYNAMIC_LOADING_OFF)).use { app ->
                app.awaitReady()

                val result = runCli(cdbHome, attachArguments(app.pid))

                assertEquals(NO_APP_EXIT_CODE, result.statusCode, "Stderr: ${result.stderr}")
                assertTrue(result.stderr.contains(DYNAMIC_LOADING_ON), "Stderr: ${result.stderr}")
            }
        }
    }

    private fun attach(
        cdbHome: Path,
        pid: Long,
    ) = runCli(cdbHome, attachArguments(pid) + "--json")

    private fun attachArguments(pid: Long): List<String> =
        listOf("attach", pid.toString(), "--agent", agentJar, "--timeout", attachTimeout)

    private fun awaitDumpContaining(
        cdbHome: Path,
        text: String,
    ): Boolean =
        awaitCondition(STARTUP_TIMEOUT_MS) { runCli(cdbHome, listOf("dump", "--compact")).stdout.contains(text) }
}
