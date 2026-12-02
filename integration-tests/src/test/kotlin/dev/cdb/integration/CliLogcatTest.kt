package dev.cdb.integration

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import dev.cdb.protocol.json.JsonBoolean
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

private const val READY_LINE = "cdb-sample: ready"
private const val CHATTER_ON = "-Dcdb.sample.chatter=true"
private const val CHATTER_START_FILE_NAME = "chatter-start"
private const val FOLLOW_TIMEOUT = "4s"
private const val PASSWORD_FIELD_NAME = "Password"
private const val TYPED_PASSWORD = "distinctive-secret-4417"
private const val CAPTURE_NOTE = "Recording"
private const val EXPECTED_LINE_DEADLINE_MS = 5_000L
private val EXPECT_TICK_ARGUMENTS =
    listOf("--grep", "tick", "--follow", "--tail", "0", "--timeout", "10s", "--expect")

private data class FollowedChatter(
    val arming: CliktCommandTestResult,
    val following: CliktCommandTestResult,
    val followedMs: Long,
)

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
            val isReady =
                awaitCondition(STARTUP_TIMEOUT_MS) { runCli(cdbHome, listOf("logcat")).stdout.contains(READY_LINE) }
            assertTrue(isReady, "The launch log never showed $READY_LINE")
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
        val followed = followChatter(sample, cdbHome, listOf("--json"))

        val result = followed.following
        assertTrue(followed.arming.stderr.contains(CAPTURE_NOTE), "Stderr: ${followed.arming.stderr}")
        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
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
    fun `shows an uncaught exception once and never as a stderr line`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = followChatter(sample, cdbHome, listOf("--json")).following

        val booms =
            result.stdout
                .lines()
                .filter(String::isNotEmpty)
                .map(::parseObject)
                .filter(::mentionsBoom)
        assertEquals(listOf("uncaught"), booms.map(::sourceOf), "Stdout: ${result.stdout}")
        assertTrue(booms.single().fields["uncaught"] == JsonBoolean(true), "Line: ${booms.single()}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `shows only the uncaught exception`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = followChatter(sample, cdbHome, listOf("--uncaught")).following

        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertTrue(result.stdout.contains("cdb-sample: boom"), "Stdout: ${result.stdout}")
        assertTrue(result.stdout.contains("\tat ") || result.stdout.contains("    at "), "Stdout: ${result.stdout}")
        assertFalse(result.stdout.contains("tick"), "Stdout: ${result.stdout}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `stops following at the first expected line`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val followed = followChatterWith(sample, cdbHome, EXPECT_TICK_ARGUMENTS)

        val result = followed.following
        assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
        assertEquals(1, result.stdout.lines().count { line -> line.contains("cdb-sample: tick") }, result.stdout)
        assertTrue(followed.followedMs < EXPECTED_LINE_DEADLINE_MS, "Followed for ${followed.followedMs} ms")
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
    ): FollowedChatter = followChatterWith(sample, cdbHome, listOf("--follow", "--timeout", FOLLOW_TIMEOUT) + flags)

    private fun followChatterWith(
        sample: SampleAppBuild,
        cdbHome: Path,
        followArguments: List<String>,
    ): FollowedChatter {
        val startFile = cdbHome.resolve(CHATTER_START_FILE_NAME)
        val chatter = listOf(CHATTER_ON, "-Dcdb.sample.chatterStartFile=$startFile")
        PlainSampleApp.start(sample, cdbHome, chatter).use { app ->
            app.awaitReady()
            val agentJar = System.getProperty("cdb.agentJar")
            val attached = runCli(cdbHome, listOf("attach", app.pid.toString(), "--agent", agentJar))
            check(attached.statusCode == 0) { "attach failed: ${attached.stderr}" }
            val arming = runCli(cdbHome, listOf("logcat"))
            Files.createFile(startFile)
            val startedAt = System.nanoTime()
            val following = runCli(cdbHome, listOf("logcat") + followArguments)
            val followedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt)
            return FollowedChatter(arming, following, followedMs)
        }
    }

    private fun mentionsBoom(line: JsonObject): Boolean = messageOf(line).contains("cdb-sample: boom")

    private fun messageOf(line: JsonObject): String = (line.fields["message"] as JsonString).value

    private fun sourceOf(line: JsonObject): String = (line.fields["source"] as JsonString).value
}
