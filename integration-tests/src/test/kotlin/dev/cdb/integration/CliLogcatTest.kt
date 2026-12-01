package dev.cdb.integration

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val READY_LINE = "cdb-sample: ready"
private const val CHATTER_ON = "-Dcdb.sample.chatter=true"
private const val CHATTER_DELAY = "-Dcdb.sample.chatterDelayMs=4000"
private const val FOLLOW_TIMEOUT = "4s"
private const val PASSWORD_FIELD_NAME = "Password"
private const val TYPED_PASSWORD = "distinctive-secret-4417"
private const val CAPTURE_NOTE = "Recording"

class CliLogcatTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `shows a launched app's output from its launch log`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            launchSample(cdbHome, sample)

            val isShown =
                awaitCondition(STARTUP_TIMEOUT_MS) { runCli(cdbHome, listOf("logcat")).stdout.contains(READY_LINE) }

            assertTrue(isShown, "Logcat: ${runCli(cdbHome, listOf("logcat")).stdout}")
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `shows a crashed app's last launch`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLaunchCleanup(cdbHome) {
            val launched = launchSample(cdbHome, sample)
            awaitCondition(STARTUP_TIMEOUT_MS) { runCli(cdbHome, listOf("logcat")).stdout.contains(READY_LINE) }
            runCli(cdbHome, listOf("kill", "--force"))

            val result = runCli(cdbHome, listOf("logcat", "-a", launched.name))

            assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
            assertTrue(result.stdout.contains(READY_LINE), "Stdout: ${result.stdout}")
            assertTrue(result.stderr.contains("is not running"), "Stderr: ${result.stderr}")
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `follows an attached app's chatter`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = followChatter(sample, cdbHome, listOf("--json"))

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stderr.contains(CAPTURE_NOTE), "Stderr: ${result.stderr}")
        val lines =
            result.stdout
                .lines()
                .filter(String::isNotEmpty)
                .map(::parseObject)
        assertTrue(lines.any { line -> messageOf(line).contains("cdb-sample: tick") && sourceOf(line) == "stdout" })
        val warnings = lines.filter { line -> messageOf(line).contains("cdb-sample: warning") }
        assertTrue(warnings.isNotEmpty(), "Stdout: ${result.stdout}")
        assertEquals(warnings.map(::messageOf).distinct(), warnings.map(::messageOf), "A warning showed twice")
        assertTrue(warnings.all { line -> sourceOf(line) == "jul" }, "Warnings: $warnings")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `shows only the uncaught exception`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = followChatter(sample, cdbHome, listOf("--uncaught"))

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stdout.contains("cdb-sample: boom"), "Stdout: ${result.stdout}")
        assertTrue(result.stdout.contains("\tat ") || result.stdout.contains("    at "), "Stdout: ${result.stdout}")
        assertFalse(result.stdout.contains("tick"), "Stdout: ${result.stdout}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `keeps typed passwords out of the log`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        SampleAppProcess.start(sample, cdbHome).use { app ->
            app.awaitReady()
            runCli(cdbHome, listOf("logcat"))

            val typed = runCli(cdbHome, listOf("type", TYPED_PASSWORD, "--into", PASSWORD_FIELD_NAME))
            val logged = runCli(cdbHome, listOf("logcat", "--json"))

            assertEquals(0, typed.statusCode, "Stderr: ${typed.stderr}")
            assertEquals(0, logged.statusCode, "Stderr: ${logged.stderr}")
            assertFalse(logged.stdout.contains(TYPED_PASSWORD), "Logcat: ${logged.stdout}")
        }
    }

    private fun followChatter(
        sample: SampleAppBuild,
        cdbHome: Path,
        flags: List<String>,
    ): CliktCommandTestResult =
        withLaunchCleanup(cdbHome) {
            PlainSampleApp.start(sample, cdbHome, listOf(CHATTER_ON, CHATTER_DELAY)).use { app ->
                app.awaitReady()
                val agentJar = System.getProperty("cdb.agentJar")
                val attached = runCli(cdbHome, listOf("attach", app.pid.toString(), "--agent", agentJar))
                check(attached.statusCode == 0) { "attach failed: ${attached.stderr}" }
                runCli(cdbHome, listOf("logcat", "--follow", "--timeout", FOLLOW_TIMEOUT) + flags)
            }
        }

    private fun messageOf(line: JsonObject): String = (line.fields["message"] as JsonString).value

    private fun sourceOf(line: JsonObject): String = (line.fields["source"] as JsonString).value
}
