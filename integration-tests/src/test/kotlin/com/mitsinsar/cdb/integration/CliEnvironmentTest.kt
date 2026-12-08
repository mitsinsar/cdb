package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val PRINT_ENVIRONMENT = "-Dcdb.sample.printEnvironment=true"
private const val SCREENSHOT_FILE = "shot.png"
private const val SCALED_WIDTH = 2_700L
private const val SCALED_HEIGHT = 1_200L
private val tokyoInGerman = listOf("--locale", "de-DE", "--time-zone", "Asia/Tokyo")
private val printingEnvironment = listOf("--jvm-arg", PRINT_ENVIRONMENT)
private val atScaleThree = listOf("--scale", "3")
private val scaleThreeColumn = Regex("""\bscale 3(\s|$)""")

class CliEnvironmentTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `launches with a locale and time zone`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val isShown =
            withLaunchCleanup(cdbHome) {
                launchWith(cdbHome, sample, tokyoInGerman + printingEnvironment)
                awaitLogLine(cdbHome, "locale=de-DE zone=Asia/Tokyo")
            }

        assertTrue(isShown, "The launch log never showed the German locale and the Tokyo time zone")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `launches at another scale`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir outputFolder: Path,
    ) {
        val (isScaled, screenshot) =
            withLaunchCleanup(cdbHome) {
                launchWith(cdbHome, sample, atScaleThree)
                val isScaled = awaitScaleThree(cdbHome)
                val output = outputFolder.resolve(SCREENSHOT_FILE).toString()
                isScaled to runCli(cdbHome, listOf("screenshot", "-o", output, "--json"))
            }

        assertTrue(isScaled, "cdb windows never showed scale 3")
        assertEquals(0, screenshot.statusCode, "Stderr: ${screenshot.stderr}")
        val json = parseObject(screenshot.stdout.trim())
        assertEquals(listOf(SCALED_WIDTH, SCALED_HEIGHT), listOf(numberOf(json, "width"), numberOf(json, "height")))
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `restarts with a new locale and keeps the rest`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (restart, isShown, isScaled) =
            withLaunchCleanup(cdbHome) {
                launchWith(cdbHome, sample, tokyoInGerman + atScaleThree + printingEnvironment)
                check(awaitLogLine(cdbHome, "locale=de-DE")) { "The first launch never printed its environment" }
                val restart = runCli(cdbHome, listOf("restart", "--locale", "fr-FR"))
                Triple(restart, awaitLogLine(cdbHome, "locale=fr-FR zone=Asia/Tokyo"), awaitScaleThree(cdbHome))
            }

        assertEquals(0, restart.statusCode, "Stderr: ${restart.stderr}")
        assertTrue(isShown, "The restarted app never showed the French locale and the Tokyo time zone")
        assertTrue(isScaled, "The restarted app is not at scale 3")
    }

    private fun launchWith(
        cdbHome: Path,
        sample: SampleAppBuild,
        flags: List<String>,
    ) {
        val result = runCli(cdbHome, launchSampleArguments(sample) + flags)
        check(result.statusCode == 0) { "launch failed: ${result.stderr}" }
    }

    private fun awaitLogLine(
        cdbHome: Path,
        text: String,
    ): Boolean =
        awaitCondition(STARTUP_TIMEOUT_MS) {
            runCli(cdbHome, listOf("logcat")).stdout.contains("cdb-sample: environment $text")
        }

    private fun awaitScaleThree(cdbHome: Path): Boolean =
        awaitCondition(STARTUP_TIMEOUT_MS) { windowLinesOf(cdbHome).firstOrNull()?.contains(scaleThreeColumn) == true }
}
