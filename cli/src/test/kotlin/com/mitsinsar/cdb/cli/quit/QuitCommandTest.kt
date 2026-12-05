package com.mitsinsar.cdb.cli.quit

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.client.allAliveAppDirectory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class QuitCommandTest : QuitScenario() {
    private val appLabel = CliText.appLabel(app.name, app.pid)

    @Test
    fun `prints kept running as json and exits one`() {
        keepRunningWithoutWindows()

        val result = run(listOf("quit", "--json"))

        val expected = """{"name":"SampleAppKt","pid":4812,"closedWindows":1,"keptRunning":true,"forced":false}"""
        assertEquals(expected + "\n", result.stdout)
        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals(emptyList<Any>(), stopped)
    }

    @Test
    fun `says the app keeps running and exits one`() {
        keepRunningWithoutWindows()

        val result = run(listOf("quit"))

        assertEquals("", result.stdout)
        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertTrue(
            result.stderr.contains("Use cdb kill -a 4812, or cdb quit --force -a 4812."),
            "Stderr: ${result.stderr}",
        )
    }

    @Test
    fun `says it stopped a kept-running app with force`() {
        keepRunningWithoutWindows()

        val result = run(listOf("quit", "--force"))

        assertEquals("Closed 1 window of $appLabel; it kept running, so cdb stopped it.\n", result.stdout)
        assertEquals(ExitCode.DONE.value, result.statusCode)
    }

    @Test
    fun `prints forced as json`() {
        keepRunningWithoutWindows()

        val result = run(listOf("quit", "--force", "--json"))

        val expected = """{"name":"SampleAppKt","pid":4812,"closedWindows":1,"keptRunning":true,"forced":true}"""
        assertEquals(expected + "\n", result.stdout)
        assertEquals(ExitCode.DONE.value, result.statusCode)
    }

    @Test
    fun `says it stopped an app that was still running at the timeout`() {
        exitAtMs = null

        val result = run(listOf("quit", "--force", "--timeout", "2s"))

        assertEquals("$appLabel was still running after 2s, so cdb stopped it.\n", result.stdout)
        assertEquals(ExitCode.DONE.value, result.statusCode)
    }

    @Test
    fun `prints a forced stop at the timeout as json`() {
        exitAtMs = null

        val result = run(listOf("quit", "--force", "--timeout", "2s", "--json"))

        val expected = """{"name":"SampleAppKt","pid":4812,"closedWindows":1,"keptRunning":false,"forced":true}"""
        assertEquals(expected + "\n", result.stdout)
        assertEquals(ExitCode.DONE.value, result.statusCode)
    }

    @Test
    fun `reports a quit when the app exits before the stop`() {
        keepRunningWithoutWindows()
        exitBeforeTheStop()

        val result = run(listOf("quit", "--force", "--json"))

        val expected = """{"name":"SampleAppKt","pid":4812,"closedWindows":1,"keptRunning":false,"forced":false}"""
        assertEquals(expected + "\n", result.stdout)
        assertEquals(ExitCode.DONE.value, result.statusCode)
    }

    @Test
    fun `exits one when the forced stop fails`() {
        keepRunningWithoutWindows()
        failTheStop()

        val result = run(listOf("quit", "--force"))

        assertEquals("", result.stdout)
        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
    }

    private fun keepRunningWithoutWindows() {
        exitAtMs = null
        windowsAnswer = { windowList(count = 0) }
    }

    private fun run(arguments: List<String>): CliktCommandTestResult {
        val command = CdbCommand().subcommands(QuitCommand(allAliveAppDirectory(home), quitSetup()))
        return command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
    }
}
