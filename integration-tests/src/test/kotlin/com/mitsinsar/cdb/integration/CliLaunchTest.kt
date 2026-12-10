@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.discovery.isProcessAlive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.util.concurrent.TimeUnit

private const val CHECK_FAILED_EXIT_CODE = 1
private const val NO_APP_EXIT_CODE = 3
private const val ATTACHED_APP_EXIT_CODE = 7
private const val NOT_READY_TIMEOUT = "1s"
private const val SLOW_UI_PROPERTY = "-Dcdb.sample.uiDelayMs=5000"
private const val SAMPLE_JAR_NAME_PREFIX = "sample-app-"
private const val LOG_FILE_FIELD = "\"logFile\":\""
private const val ATTACHED_WAIT_MS = 60_000L
private const val CLI_MAIN_CLASS = "com.mitsinsar.cdb.cli.MainKt"
private const val CDB_OUTPUT_FILE = "cdb.out"
private const val LAUNCHED_LINE_START = "Launched "
private const val CDB_EXIT_TIMEOUT_MS = 30_000L
private const val NEVER_SHOWN_UI_PROPERTY = "-Dcdb.sample.uiDelayMs=60000"

// Git's sh on Windows numbers its own processes, and keeps the Windows pid of each in /proc/<pid>/winpid.
private const val BACKGROUND_JVM_SCRIPT = """
"${'$'}1" ${'$'}5 $NEVER_SHOWN_UI_PROPERTY -cp "${'$'}2" $SAMPLE_MAIN_CLASS &
background=${'$'}!
if [ -r /proc/${'$'}background/winpid ]; then cat /proc/${'$'}background/winpid; else echo ${'$'}background; fi > "${'$'}3"
while [ -z "${'$'}(ls "${'$'}4" 2>/dev/null)" ]; do sleep 0.1; done
exit 1
"""
private const val EXIT_AFTER_TRIGGER_SOURCE = """
public class ExitAfterTrigger {
    public static void main(String[] arguments) throws Exception {
        java.nio.file.Path trigger = java.nio.file.Path.of(arguments[0]);
        while (!java.nio.file.Files.exists(trigger)) {
            Thread.sleep(20);
        }
        System.exit(7);
    }
}
"""

class CliLaunchTest {
    private val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
    private val agentJar = System.getProperty("cdb.agentJar")

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `launches a jar and returns once its window shows`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            val launched = launch(cdbHome, jarArguments(sample))
            val devices = runCli(cdbHome, listOf("devices"))

            assertEquals(0, launched.statusCode, "Stderr: ${launched.stderr}")
            assertTrue(launched.stdout.startsWith("Launched $SAMPLE_JAR_NAME_PREFIX"), "Stdout: ${launched.stdout}")
            assertTrue(devices.stdout.contains("1 window"), "Devices: ${devices.stdout}")
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `launches a start script through jdk java options`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            val launched =
                launch(
                    cdbHome,
                    listOf(
                        "--env",
                        "JAVA_HOME=${System.getProperty("java.home")}",
                        "--env",
                        "JDK_JAVA_OPTIONS=$hiddenSampleJvmOptions",
                        "--",
                        sample.startScript.toString(),
                    ),
                )

            assertEquals(0, launched.statusCode, "Stderr: ${launched.stderr}")
            assertTrue(launched.stdout.startsWith("Launched SampleAppKt"), "Stdout: ${launched.stdout}")
            assertEquals(1, liveApps(cdbHome).size)
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `writes the app output to an owner-only log file`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        assumeTrue(
            FileSystems.getDefault().supportedFileAttributeViews().contains("posix"),
            "No POSIX permissions here",
        )
        withLaunchCleanup(cdbHome) {
            val launched = launch(cdbHome, listOf("--json") + jarArguments(sample))
            val logFile = Path.of(launched.stdout.substringAfter(LOG_FILE_FIELD).substringBefore('"'))

            assertEquals(0, launched.statusCode, "Stderr: ${launched.stderr}")
            assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(logFile)))
            assertTrue(awaitCondition(STARTUP_TIMEOUT_MS) { Files.readString(logFile).contains(READY_LINE) })
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `stops the app when it is not ready in time`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            val launched =
                launch(
                    cdbHome,
                    listOf("--timeout", NOT_READY_TIMEOUT) + jarArguments(sample, SLOW_UI_PROPERTY),
                )

            assertEquals(CHECK_FAILED_EXIT_CODE, launched.statusCode, "Stderr: ${launched.stderr}")
            assertTrue(launched.stderr.startsWith("The app was not ready within 1s"), "Stderr: ${launched.stderr}")
            assertEquals(emptyList<ProcessHandle>(), processesUsing(cdbHome))
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `keeps the app with keep on failure`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            val arguments = listOf("--timeout", NOT_READY_TIMEOUT, "--keep-on-failure")
            val launched = launch(cdbHome, arguments + jarArguments(sample, SLOW_UI_PROPERTY))

            assertEquals(CHECK_FAILED_EXIT_CODE, launched.statusCode, "Stderr: ${launched.stderr}")
            assertEquals(1, processesUsing(cdbHome).size)
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `stops a background jvm of the launch when the command exits early`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            val (launched, backgroundPid) = launchBackgroundJvmScript(sample, cdbHome, emptyList())

            assertEquals(NO_APP_EXIT_CODE, launched.statusCode, "Stderr: ${launched.stderr}")
            assertFalse(isProcessAlive(backgroundPid), "The background JVM $backgroundPid is still running")
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `keeps a background jvm of the launch with keep on failure`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            val (launched, backgroundPid) = launchBackgroundJvmScript(sample, cdbHome, listOf("--keep-on-failure"))

            assertEquals(NO_APP_EXIT_CODE, launched.statusCode, "Stderr: ${launched.stderr}")
            assertTrue(isProcessAlive(backgroundPid), "The background JVM $backgroundPid was stopped")
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `stops the half-started app when cdb is terminated during the wait`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        assumeTerminationRunsShutdownHooks()
        withLaunchCleanup(cdbHome) {
            val arguments =
                listOf("--agent", agentJar, "--timeout", "60s") + jarArguments(sample, NEVER_SHOWN_UI_PROPERTY)
            val cdb = startCdbProcess(cdbHome, listOf("launch") + arguments)
            val isAgentUp = awaitCondition(STARTUP_TIMEOUT_MS) { liveApps(cdbHome).isNotEmpty() }
            cdb.destroy()
            val hasCdbExited = cdb.waitFor(CDB_EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)

            assertTrue(isAgentUp, "The launched app's agent never came up")
            assertTrue(hasCdbExited, "cdb did not exit after it was terminated")
            assertEquals(emptyList<ProcessHandle>(), processesUsing(cdbHome))
        }
    }

    @Test
    fun `reports a non-zero early exit with the log tail`(
        @TempDir cdbHome: Path,
    ) {
        val missingClasses = cdbHome.resolve("no-classes").toString()

        val launched = launch(cdbHome, listOf("--", java, "-cp", missingClasses, "NoSuchMain"))

        assertEquals(NO_APP_EXIT_CODE, launched.statusCode, "Stderr: ${launched.stderr}")
        assertTrue(launched.stderr.startsWith("The app exited with code 1 before"), "Stderr: ${launched.stderr}")
        assertTrue(launched.stderr.contains("NoSuchMain"), "Stderr: ${launched.stderr}")
    }

    @Test
    fun `hints at another copy when the command exits cleanly and no app comes up`(
        @TempDir cdbHome: Path,
    ) {
        val launched = launch(cdbHome, listOf("--timeout", NOT_READY_TIMEOUT, "--inject", "env", "--", "true"))

        assertEquals(CHECK_FAILED_EXIT_CODE, launched.statusCode, "Stderr: ${launched.stderr}")
        assertTrue(launched.stderr.contains("is another copy already running?"), "Stderr: ${launched.stderr}")
    }

    @Test
    fun `exits with the app's code when attached`(
        @TempDir cdbHome: Path,
    ) {
        val source = Files.writeString(cdbHome.resolve("ExitAfterTrigger.java"), EXIT_AFTER_TRIGGER_SOURCE)
        val trigger = cdbHome.resolve("exit-now")
        val app = listOf("--", java, source.toString(), trigger.toString())
        val arguments = listOf("launch", "--agent", agentJar, "--attach", "--until", "agent") + app

        withLaunchCleanup(cdbHome) {
            val cdb = startCdbProcess(cdbHome, arguments)
            val hasReportedReady =
                awaitCondition(STARTUP_TIMEOUT_MS) { cdbOutput(cdbHome).contains(LAUNCHED_LINE_START) }
            Files.createFile(trigger)
            val hasCdbExited = cdb.waitFor(ATTACHED_WAIT_MS, TimeUnit.MILLISECONDS)

            assertTrue(hasReportedReady, "cdb never reported the app ready. Output: ${cdbOutput(cdbHome)}")
            assertTrue(hasCdbExited, "cdb did not exit after the app did")
            assertEquals(ATTACHED_APP_EXIT_CODE, cdb.exitValue(), "Output: ${cdbOutput(cdbHome)}")
        }
    }

    private fun launch(
        cdbHome: Path,
        arguments: List<String>,
    ): CliktCommandTestResult = runCli(cdbHome, listOf("launch", "--agent", agentJar) + arguments)

    private fun cdbOutput(cdbHome: Path): String {
        val output = cdbHome.resolve(CDB_OUTPUT_FILE)
        if (!Files.exists(output)) return ""
        return Files.readString(output)
    }

    private fun startCdbProcess(
        cdbHome: Path,
        arguments: List<String>,
    ): Process {
        val command = listOf(java, "-cp", System.getProperty("java.class.path"), CLI_MAIN_CLASS) + arguments
        val builder =
            ProcessBuilder(
                command,
            ).redirectErrorStream(true).redirectOutput(cdbHome.resolve(CDB_OUTPUT_FILE).toFile())
        builder.environment()["CDB_HOME"] = cdbHome.toString()
        return builder.start()
    }

    private fun launchBackgroundJvmScript(
        sample: SampleAppBuild,
        cdbHome: Path,
        flags: List<String>,
    ): Pair<CliktCommandTestResult, Long> {
        val script = Files.writeString(cdbHome.resolve("background-jvm.sh"), BACKGROUND_JVM_SCRIPT)
        val pidFile = cdbHome.resolve("background-jvm.pid")
        val appsFolder = cdbHome.resolve("apps").toString()
        val command =
            listOf(
                "--",
                "sh",
                script.toString(),
                java,
                sample.classpath,
                pidFile.toString(),
                appsFolder,
                hiddenSampleJvmOptions,
            )
        val launched = launch(cdbHome, flags + command)
        return launched to Files.readString(pidFile).trim().toLong()
    }

    private fun jarArguments(
        sample: SampleAppBuild,
        vararg jvmArguments: String,
    ): List<String> {
        val jvmArgumentFlags =
            (hiddenSampleJvmArguments + jvmArguments).flatMap { argument ->
                listOf("--jvm-arg", argument)
            }
        return listOf("--java", java) + jvmArgumentFlags + listOf("--jar", sample.appJar.toString())
    }
}
