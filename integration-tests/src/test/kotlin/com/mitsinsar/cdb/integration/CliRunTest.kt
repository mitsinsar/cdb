package com.mitsinsar.cdb.integration

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.mitsinsar.cdb.cli.step.stepLabel
import com.mitsinsar.cdb.protocol.discovery.PortFileLocation
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Files
import java.nio.file.Path

private const val CHECK_FAILED_EXIT_CODE = 1
private const val SCREENSHOT_FILE_NAME = "shot.png"
private const val QUIT_TIMEOUT_MS = 30_000L
private const val SECRET_NAME = "SAMPLE_PASSWORD"
private const val SECRET_VALUE = "zebra-pass-91"

class CliRunTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `runs a script from launch to quit`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir scriptFolder: Path,
    ) {
        val screenshot = scriptFolder.resolve(SCREENSHOT_FILE_NAME)
        val steps =
            listOf(
                "wait Increment",
                "tap Increment",
                "wait \"Count: 1\"",
                "assert \"Count: 1\"",
                scriptLine("screenshot", "-o", screenshot.toString()),
                "logcat --uncaught --expect-none",
                "quit",
            )
        val script = SampleScript(sample, "ScriptedFlow", steps).writeTo(scriptFolder)

        withAppKilled(cdbHome, "ScriptedFlow") {
            val result = runScript(cdbHome, listOf(script.toString()))

            assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
            assertTrue(lastLineOf(result.stdout).startsWith("Ran 8 steps from $script"), "Stdout: ${result.stdout}")
            assertTrue(Files.exists(screenshot), "No screenshot at $screenshot")
            assertTrue(awaitCondition(QUIT_TIMEOUT_MS) { portFilesIn(cdbHome).isEmpty() }, "Port files left behind")
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `stops at a misspelled step and names its line`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir scriptFolder: Path,
    ) {
        val script = SampleScript(sample, "MisspelledFlow", listOf("tap Incremnt", "quit")).writeTo(scriptFolder)

        withAppKilled(cdbHome, "MisspelledFlow") {
            val result = runScript(cdbHome, listOf(script.toString()))

            assertEquals(CHECK_FAILED_EXIT_CODE, result.statusCode, "Stderr: ${result.stderr}")
            assertTrue(result.stderr.contains("No element \"Incremnt\""), "Stderr: ${result.stderr}")
            assertTrue(result.stderr.contains("Stopped at $script:2, step 2 of 3"), "Stderr: ${result.stderr}")
            assertTrue(isRunning(cdbHome, "MisspelledFlow"), "The app quit although the quit step never ran")
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports a run as json`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir scriptFolder: Path,
    ) {
        val script = SampleScript(sample, "JsonFlow", listOf("windows")).writeTo(scriptFolder)

        withAppKilled(cdbHome, "JsonFlow") {
            val result = runScript(cdbHome, listOf(script.toString(), "--json"))

            assertEquals(0, result.statusCode, "Stderr: ${result.stderr}")
            val report = parseObject(result.stdout.trim())
            assertEquals(JsonNumber(0.0), report.fields["exitCode"])
            assertEquals(1, windowsOfSecondStep(report).items.size, "Report: $report")
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `runs a script with a variable and a secret`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
        @TempDir scriptFolder: Path,
    ) {
        val steps = listOf("wait \${BUTTON}", "tap \${BUTTON}", "type \"\${$SECRET_NAME}\" --into Password", "quit")
        val script = SampleScript(sample, "VariableFlow", steps).writeTo(scriptFolder)
        val arguments = listOf("run", script.toString(), "--var", "BUTTON=Increment", "--secret", SECRET_NAME)

        withAppKilled(cdbHome, "VariableFlow") {
            val text = runWithSecret(cdbHome, arguments)
            val json = runWithSecret(cdbHome, arguments + "--json")

            assertEquals(0, text.exitCode, "Stderr: ${text.stderr}")
            assertEquals(0, json.exitCode, "Stderr: ${json.stderr}")
            val allOutput = listOf(text.stdout, text.stderr, json.stdout, json.stderr).joinToString("\n")
            assertFalse(allOutput.contains(SECRET_VALUE), allOutput)
            assertTrue(text.stderr.contains("$script:3  tap Increment"), "Stderr: ${text.stderr}")
        }
    }

    private fun runWithSecret(
        cdbHome: Path,
        arguments: List<String>,
    ): ShellOutcome = runCliProcess(CliProcessRequest(cdbHome, arguments, mapOf(SECRET_NAME to SECRET_VALUE)))

    private fun runScript(
        cdbHome: Path,
        arguments: List<String>,
    ): CliktCommandTestResult = runCli(cdbHome, listOf("run") + arguments)

    private fun withAppKilled(
        cdbHome: Path,
        appName: String,
        test: () -> Unit,
    ) {
        try {
            test()
        } finally {
            killIfRunning(cdbHome, appName)
        }
    }

    private fun killIfRunning(
        cdbHome: Path,
        appName: String,
    ) {
        if (isRunning(cdbHome, appName)) runCli(cdbHome, listOf("kill", "-a", appName, "--force"))
    }

    private fun isRunning(
        cdbHome: Path,
        appName: String,
    ): Boolean = liveApps(cdbHome).any { app -> app.name == appName }

    private fun portFilesIn(cdbHome: Path): List<Path> {
        val appsFolder = PortFileLocation.appsDirectory(cdbHome)
        if (!Files.isDirectory(appsFolder)) return emptyList()
        return Files.list(appsFolder).use { files -> files.toList() }
    }

    private fun lastLineOf(output: String): String = output.lines().last(String::isNotEmpty)

    private fun windowsOfSecondStep(report: JsonObject): JsonArray {
        val steps = report.fields["steps"] as JsonArray
        val output = (steps.items[1] as JsonObject).fields["output"] as JsonArray
        return (output.items[0] as JsonObject).fields["windows"] as JsonArray
    }
}

// A step label hides typed text, so this quotes only lines of commands that take none, such as screenshot.
private fun scriptLine(vararg words: String): String = stepLabel(words.toList())
