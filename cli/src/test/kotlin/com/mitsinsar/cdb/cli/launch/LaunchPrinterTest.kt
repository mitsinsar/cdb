package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

private const val TIMEOUT_MS = 30_000L

class LaunchPrinterTest {
    private val notes = samplePortFile(pid = 4812, name = "Notes")
    private val logFile = Path.of("/home/me/.cdb/logs/launch-1.log")
    private val launched = LaunchedApp(notes, "launch-1", logFile)

    @Test
    fun `prints the launched app with its log`() {
        val text = LaunchPrinter.text(launched)

        assertEquals("Launched Notes (pid 4812). Log: /home/me/.cdb/logs/launch-1.log", text)
    }

    @Test
    fun `prints the launched app as json`() {
        val json = LaunchPrinter.json(launched).toJsonText()

        val expected =
            "{\"name\":\"Notes\",\"pid\":4812,\"launchId\":\"launch-1\"," +
                "\"logFile\":\"/home/me/.cdb/logs/launch-1.log\",\"agentVersion\":\"0.1.0\"}"
        assertEquals(expected, json)
    }

    @Test
    fun `reports an early exit with the log tail`() {
        val context = contextWithTail(listOf("Error: Could not find or load main class NoSuchMain"))

        val text = LaunchPrinter.failedEarly(ReadinessState.FailedEarly(1), context, Cleanup.NOTHING_LEFT)

        val expected =
            "The app exited with code 1 before it was ready.\n" +
                "Last lines of the app's output (/home/me/.cdb/logs/launch-1.log):\n" +
                "Error: Could not find or load main class NoSuchMain"
        assertEquals(expected, text)
    }

    @Test
    fun `words a missing java instrument module as a packaged app`() {
        val context = contextWithTail(listOf("java.lang.module.FindException: Module java.instrument not found"))

        val text = LaunchPrinter.failedEarly(ReadinessState.FailedEarly(1), context, Cleanup.NOTHING_LEFT)

        assertEquals(LaunchText.packagedApp("MyApp.jar"), text.lines().first())
    }

    @Test
    fun `gives the single instance hint after a zero exit with no app`() {
        val timedOut = ReadinessState.TimedOut(LaunchStage.PROCESS_STARTED, hasExitedCleanly = true)

        val text = LaunchPrinter.timedOut(timedOut, contextWithTail(emptyList()), Cleanup.NOTHING_LEFT)

        val expected =
            "The command exited with code 0 and no app came up within 30s; is another copy already running?"
        assertEquals(expected, text)
    }

    @Test
    fun `names the stage reached when the app is not ready in time`() {
        val timedOut = ReadinessState.TimedOut(LaunchStage.AGENT_UP, hasExitedCleanly = false)

        val text = LaunchPrinter.timedOut(timedOut, contextWithTail(emptyList()), Cleanup.KEPT)

        val expected =
            "The app was not ready within 30s: the agent came up, but the app's UI did not start. " +
                LaunchOutcomeText.KEPT_RUNNING
        assertEquals(expected, text)
    }

    @Test
    fun `says it stopped what the launch started after an early exit`() {
        val text =
            LaunchPrinter.failedEarly(
                ReadinessState.FailedEarly(1),
                contextWithTail(emptyList()),
                Cleanup.STOPPED,
            )

        assertEquals("The app exited with code 1 before it was ready. ${LaunchOutcomeText.STOPPED}", text)
    }

    @Test
    fun `says what the launch started is still running when stopping it failed`() {
        val text =
            LaunchPrinter.failedEarly(
                ReadinessState.FailedEarly(1),
                contextWithTail(emptyList()),
                Cleanup.STILL_RUNNING,
            )

        assertEquals("The app exited with code 1 before it was ready. ${LaunchOutcomeText.STILL_RUNNING}", text)
    }

    private fun contextWithTail(logTail: List<String>): FailureContext =
        FailureContext(TIMEOUT_MS, "MyApp.jar", logFile, logTail)
}
