@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.discovery.isProcessAlive
import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.discovery.PortFileCodec
import com.mitsinsar.cdb.protocol.discovery.PortFileLocation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.net.ServerSocket
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

private const val CHECK_FAILED_EXIT_CODE = 1
private const val NO_APP_EXIT_CODE = 3
private const val SLOW_EXIT_PROPERTY = "cdb.sample.slowExitMs"
private const val BLOCKING_EXIT_MS = "60000"
private const val SHORT_TIMEOUT = "1s"
private const val UNRELATED_PROCESS_SECONDS = "30"
private const val LONG_AGO = "2000-01-01T00:00:00Z"
private const val UNANSWERED_TOKEN = "no-agent-answers-this-token"
private const val REUSED_PID_APP_NAME = "Reused"
private const val EXIT_TIMEOUT_MS = 10_000L

class CliKillTest {
    private val blockingExit = SampleAppOptions(systemProperties = mapOf(SLOW_EXIT_PROPERTY to BLOCKING_EXIT_MS))

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `stops an app gracefully`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        SampleAppProcess.start(sample, cdbHome).use { app ->
            app.awaitReady()

            val result = runCli(cdbHome, listOf("kill"))

            assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
            assertEquals(expectedStoppedLines(app.portFile), result.stdout)
            assertFalse(isProcessAlive(app.portFile.pid))
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `forces an app whose shutdown hook blocks`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        SampleAppProcess.start(sample, cdbHome, blockingExit).use { app ->
            app.awaitReady()

            val result = runCli(cdbHome, listOf("kill", "--timeout", SHORT_TIMEOUT, "--json"))

            assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
            assertEquals(
                """[{"name":"${app.portFile.name}","pid":${app.portFile.pid},"how":"forced"}]""" + "\n",
                result.stdout,
            )
            assertFalse(isProcessAlive(app.portFile.pid))
            assertFalse(Files.exists(PortFileLocation.pathFor(cdbHome, app.portFile.pid)))
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `removes the port file of an app it forces at once`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        SampleAppProcess.start(sample, cdbHome).use { app ->
            app.awaitReady()

            val result = runCli(cdbHome, listOf("kill", "--force", "--json"))

            assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
            assertEquals(
                """[{"name":"${app.portFile.name}","pid":${app.portFile.pid},"how":"forced"}]""" + "\n",
                result.stdout,
            )
            assertFalse(isProcessAlive(app.portFile.pid))
            assertFalse(Files.exists(PortFileLocation.pathFor(cdbHome, app.portFile.pid)))
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `leaves a blocking app running with no force and exits one`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        SampleAppProcess.start(sample, cdbHome, blockingExit).use { app ->
            app.awaitReady()
            try {
                val result = runCli(cdbHome, listOf("kill", "--timeout", SHORT_TIMEOUT, "--no-force"))

                assertEquals(CHECK_FAILED_EXIT_CODE, result.statusCode, "Stderr: ${result.stderr}")
                assertEquals("${app.portFile.name} (pid ${app.portFile.pid}) is still running\n", result.stdout)
                assertTrue(isProcessAlive(app.portFile.pid))
            } finally {
                forceStop(app.portFile.pid)
            }
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `stops every app with all`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        SampleAppProcess.start(sample, cdbHome).use { first ->
            SampleAppProcess.start(sample, cdbHome).use { second ->
                first.awaitReady()
                second.awaitReady()

                val result = runCli(cdbHome, listOf("kill", "--all"))

                assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
                assertEquals(expectedStoppedLines(first.portFile, second.portFile), result.stdout)
                assertFalse(isProcessAlive(first.portFile.pid))
                assertFalse(isProcessAlive(second.portFile.pid))
            }
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `stops the verified apps with all and refuses the rest`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val unrelated = ProcessBuilder("sleep", UNRELATED_PROCESS_SECONDS).start()
        try {
            SampleAppProcess.start(sample, cdbHome).use { app ->
                app.awaitReady()
                val stalePortFile = writeReusedPidPortFile(cdbHome, unrelated.pid())

                val result = runCli(cdbHome, listOf("kill", "--all"))

                assertEquals(NO_APP_EXIT_CODE, result.statusCode, "Stderr: ${result.stderr}")
                assertEquals(expectedStoppedLines(app.portFile), result.stdout)
                assertFalse(isProcessAlive(app.portFile.pid))
                assertTrue(unrelated.isAlive)
                assertFalse(Files.exists(stalePortFile))
            }
        } finally {
            unrelated.destroyForcibly().waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        }
    }

    @Test
    fun `never signals a process that reused the pid`(
        @TempDir cdbHome: Path,
    ) {
        val unrelated = ProcessBuilder("sleep", UNRELATED_PROCESS_SECONDS).start()
        try {
            val portFile = writeReusedPidPortFile(cdbHome, unrelated.pid())

            val result = runCli(cdbHome, listOf("kill", "-a", unrelated.pid().toString()))

            assertEquals(NO_APP_EXIT_CODE, result.statusCode, "Stderr: ${result.stderr}")
            assertTrue(unrelated.isAlive)
            assertFalse(Files.exists(portFile))
        } finally {
            unrelated.destroyForcibly().waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        }
    }

    private fun expectedStoppedLines(vararg apps: PortFile): String =
        apps.sortedBy(PortFile::pid).joinToString("") { app -> stoppedLineOf("${app.name} (pid ${app.pid})") }

    // Windows cannot ask a process to quit, so kill forces it at once there.
    private fun stoppedLineOf(appLabel: String): String {
        if (ProcessHandle.current().supportsNormalTermination()) return "Stopped $appLabel\n"
        return "Forced $appLabel to stop\n"
    }

    private fun writeReusedPidPortFile(
        cdbHome: Path,
        pid: Long,
    ): Path {
        val portFile =
            PortFile(
                pid = pid,
                port = freePort(),
                token = UNANSWERED_TOKEN,
                name = REUSED_PID_APP_NAME,
                agentVersion = "0.1.0",
                protocolVersion = ProtocolVersion.CURRENT,
                startedAt = LONG_AGO,
            )
        Files.createDirectories(PortFileLocation.appsDirectory(cdbHome))
        val path = PortFileLocation.pathFor(cdbHome, pid)
        Files.writeString(path, PortFileCodec.encode(portFile))
        return path
    }

    private fun freePort(): Int = ServerSocket(0).use { socket -> socket.localPort }

    private fun forceStop(pid: Long) {
        ProcessHandle.of(pid).ifPresent { process ->
            process.destroyForcibly()
            process.onExit().get(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        }
    }
}
