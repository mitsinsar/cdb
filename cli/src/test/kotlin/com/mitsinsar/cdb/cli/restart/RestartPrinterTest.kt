package com.mitsinsar.cdb.cli.restart

import com.mitsinsar.cdb.cli.jsonTextOf
import com.mitsinsar.cdb.cli.launch.LaunchedApp
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class RestartPrinterTest {
    private val newApp = samplePortFile(pid = 4901L, name = "SampleAppKt")
    private val logFile = Path.of("/home/me/.cdb/logs/launch-2.log")
    private val launched = LaunchedApp(newApp, "launch-2", logFile)

    @Test
    fun `prints both pids and the log`() {
        val restarted = RestartOutcome.Restarted(launched, previousPid = 4812L, stopped = PreviousStop.GRACEFUL)

        val expected =
            "Restarted SampleAppKt: pid 4812 stopped, pid 4901 started. Log: $logFile"
        assertEquals(expected, RestartPrinter.text(restarted))
    }

    @Test
    fun `prints a start of an app that was not running`() {
        val restarted =
            RestartOutcome.Restarted(launched.copy(logFile = null), previousPid = 4812L, PreviousStop.NOT_RUNNING)

        assertEquals("Started SampleAppKt again (pid 4901); it was not running.", RestartPrinter.text(restarted))
    }

    @Test
    fun `writes launch's fields plus previous pid and how it stopped`() {
        val restarted = RestartOutcome.Restarted(launched, previousPid = 4812L, stopped = PreviousStop.NOT_RUNNING)

        val expected =
            """{"name":"SampleAppKt","pid":4901,"launchId":"launch-2","logFile":${jsonTextOf(logFile)},""" +
                """"agentVersion":"0.1.0","previousPid":4812,"stopped":"not_running"}"""
        assertEquals(expected, RestartPrinter.json(restarted).toJsonText())
    }
}
