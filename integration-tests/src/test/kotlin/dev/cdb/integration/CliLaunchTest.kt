package dev.cdb.integration

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

private const val CHECK_FAILED_EXIT_CODE = 1
private const val NO_APP_EXIT_CODE = 3
private const val ATTACHED_APP_EXIT_CODE = 7
private const val NOT_READY_TIMEOUT = "1s"
private const val SLOW_UI_PROPERTY = "-Dcdb.sample.uiDelayMs=5000"
private const val HIDDEN_FROM_DOCK = "-Dapple.awt.UIElement=true"
private const val READY_LINE = "cdb-sample: ready"
private const val SAMPLE_JAR_NAME_PREFIX = "sample-app-"
private const val LOG_FILE_FIELD = "\"logFile\":\""
private const val ATTACHED_WAIT_MS = 60_000L
private const val EXIT_AFTER_TRIGGER_SOURCE = """
public class ExitAfterTrigger {
    public static void main(String[] arguments) throws Exception {
        java.nio.file.Path trigger = java.nio.file.Path.of(arguments[0]);
        while (!java.nio.file.Files.exists(trigger)) {
            Thread.sleep(20);
        }
        Thread.sleep(2000);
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
                        "JDK_JAVA_OPTIONS=$HIDDEN_FROM_DOCK",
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

        val launched =
            withLaunchCleanup(cdbHome) {
                val attached =
                    CompletableFuture.supplyAsync {
                        launch(
                            cdbHome,
                            listOf("--attach", "--until", "agent", "--", java, source.toString(), trigger.toString()),
                        )
                    }
                awaitCondition(STARTUP_TIMEOUT_MS) { liveApps(cdbHome).isNotEmpty() }
                Files.createFile(trigger)
                attached.get(ATTACHED_WAIT_MS, TimeUnit.MILLISECONDS)
            }

        assertEquals(ATTACHED_APP_EXIT_CODE, launched.statusCode, "Stderr: ${launched.stderr}")
        assertTrue(launched.stderr.startsWith("Launched "), "Stderr: ${launched.stderr}")
    }

    private fun launch(
        cdbHome: Path,
        arguments: List<String>,
    ): CliktCommandTestResult = runCli(cdbHome, listOf("launch", "--agent", agentJar) + arguments)

    private fun jarArguments(
        sample: SampleAppBuild,
        vararg jvmArguments: String,
    ): List<String> {
        val jvmArgumentFlags =
            (listOf(HIDDEN_FROM_DOCK) + jvmArguments).flatMap { argument ->
                listOf("--jvm-arg", argument)
            }
        return listOf("--java", java) + jvmArgumentFlags + listOf("--jar", sample.appJar.toString())
    }
}
