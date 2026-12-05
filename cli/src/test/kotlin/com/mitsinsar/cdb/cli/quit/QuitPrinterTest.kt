package com.mitsinsar.cdb.cli.quit

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.mcp.MCP_QUIT_NAMES
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class QuitPrinterTest {
    private val app = samplePortFile(pid = 4812L, name = "SampleAppKt")

    @Test
    fun `prints the quit line`() {
        assertEquals("SampleAppKt (pid 4812) quit.", QuitPrinter.text(QuitOutcome.Quit(app, closedWindows = 1)))
    }

    @Test
    fun `writes the windows it closed`() {
        val json = QuitPrinter.json(QuitOutcome.Quit(app, closedWindows = 1)).toJsonText()

        assertEquals("""{"name":"SampleAppKt","pid":4812,"closedWindows":1,"keptRunning":false,"forced":false}""", json)
    }

    @Test
    fun `writes null windows when unknown`() {
        val json = QuitPrinter.json(QuitOutcome.Quit(app, closedWindows = null)).toJsonText()

        assertEquals(
            """{"name":"SampleAppKt","pid":4812,"closedWindows":null,"keptRunning":false,"forced":false}""",
            json,
        )
    }

    @Test
    fun `explains a still running app`() {
        val outcome = QuitOutcome.StillRunning(app, 10_000L, closedWindows = 1)

        val failure = QuitPrinter.stillRunning(outcome, CLI_QUIT_NAMES)

        val expected =
            "SampleAppKt (pid 4812) is still running 10s after its windows were asked to close. " +
                "It may be asking something, such as whether to save: run cdb dump -a 4812 to see. " +
                "cdb kill -a 4812 stops it, and so does cdb quit --force, even then."
        assertEquals(expected, failure.message)
    }

    @Test
    fun `prints kept running as json`() {
        val json = QuitPrinter.keptRunningJson(QuitOutcome.KeptRunning(app, closedWindows = 2)).toJsonText()

        assertEquals(
            """{"name":"SampleAppKt","pid":4812,"closedWindows":2,"keptRunning":true,"forced":false}""",
            json,
        )
    }

    @Test
    fun `explains an app that keeps running without windows`() {
        val failure = QuitPrinter.keptRunning(QuitOutcome.KeptRunning(app, closedWindows = 2), CLI_QUIT_NAMES)

        val expected =
            "All windows of SampleAppKt (pid 4812) closed; the app keeps running " +
                "(it may live in the menu bar, or still be shutting down). " +
                "Use cdb kill -a 4812, or cdb quit --force -a 4812."
        assertEquals(expected, failure.message)
        assertEquals(ExitCode.CHECK_FAILED, failure.exitCode)
    }

    @Test
    fun `names the tools of another front end`() {
        val names = QuitNames("the kill tool", "quit with force", "the dump tool") { pid -> " for $pid" }

        val failure = QuitPrinter.keptRunning(QuitOutcome.KeptRunning(app, closedWindows = 2), names)

        assertTrue(
            failure.message.endsWith("Use the kill tool for 4812, or quit with force for 4812."),
            failure.message,
        )
    }

    @Test
    fun `says how many windows it closed before stopping the app`() {
        val text = ForcedQuitPrinter.text(QuitOutcome.Forced(app, closedWindows = 2))

        assertEquals("Closed 2 windows of SampleAppKt (pid 4812); it kept running, so cdb stopped it.", text)
    }

    @Test
    fun `says the windows it closed when their number is unknown`() {
        val text = ForcedQuitPrinter.text(QuitOutcome.Forced(app, closedWindows = null))

        assertEquals("Closed the windows of SampleAppKt (pid 4812); it kept running, so cdb stopped it.", text)
    }

    @Test
    fun `says the app was still running at the timeout when it stopped it`() {
        val text = ForcedQuitPrinter.timeoutText(QuitOutcome.ForcedAtTimeout(app, 10_000L, closedWindows = 2))

        assertEquals("SampleAppKt (pid 4812) was still running after 10s, so cdb stopped it.", text)
    }

    @Test
    fun `explains a still running app in the words of another front end`() {
        val outcome = QuitOutcome.StillRunning(app, 10_000L, closedWindows = 1)

        val failure = QuitPrinter.stillRunning(outcome, MCP_QUIT_NAMES)

        val expected =
            "SampleAppKt (pid 4812) is still running 10s after its windows were asked to close. " +
                "It may be asking something, such as whether to save: " +
                "run the dump tool for \"app\": \"4812\" to see. " +
                "the kill tool for \"app\": \"4812\" stops it, and so does quit with \"force\", even then."
        assertEquals(expected, failure.message)
    }

    @Test
    fun `explains an app with no window`() {
        val failure = QuitPrinter.noWindow(QuitOutcome.NoWindow(app), CLI_QUIT_NAMES)

        val expected =
            "SampleAppKt (pid 4812) has no open window to close, so it cannot be asked to quit the way a user " +
                "would. Stop it with cdb kill -a 4812."
        assertEquals(expected, failure.message)
    }

    @Test
    fun `explains an app with no window in the words of another front end`() {
        val failure = QuitPrinter.noWindow(QuitOutcome.NoWindow(app), MCP_QUIT_NAMES)

        assertTrue(failure.message.endsWith("Stop it with the kill tool for \"app\": \"4812\"."), failure.message)
    }
}
