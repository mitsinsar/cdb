package com.mitsinsar.cdb.cli.quit

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.COMMAND_QUIT
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val TIMEOUT_MS = 10_000L
private const val SHORT_TIMEOUT_MS = 1_100L

class AppQuitterTest : QuitScenario() {
    @Test
    fun `quits an app that exits in time`() {
        val outcome = quitter().quit(null, TIMEOUT_MS)

        assertEquals(QuitOutcome.Quit(app, closedWindows = 1), outcome)
        assertEquals(emptyList<PortFile>(), removed)
    }

    @Test
    fun `reports an app that has no window`() {
        quitAnswer = answered(CommandResult.QuitRequested(closedWindows = 0))

        assertEquals(QuitOutcome.NoWindow(app), quitter().quit(null, TIMEOUT_MS))
        assertEquals(emptyList<Pair<Long, Long>>(), waits)
    }

    @Test
    fun `reports an app still running at the timeout`() {
        exitAtMs = null

        val outcome = quitter().quit(null, TIMEOUT_MS)

        assertEquals(QuitOutcome.StillRunning(app, TIMEOUT_MS, closedWindows = 1), outcome)
        assertEquals(TIMEOUT_MS, waits.sumOf { wait -> wait.second })
    }

    @Test
    fun `reports kept running a second after the windows are gone`() {
        exitAtMs = null
        windowsAnswer = { windowList(count = 0) }

        val outcome = quitter().quit(null, TIMEOUT_MS)

        assertEquals(QuitOutcome.KeptRunning(app, closedWindows = 1), outcome)
        assertEquals(1_250L, nowMs)
    }

    @Test
    fun `stops a kept-running app with force`() {
        exitAtMs = null
        windowsAnswer = { windowList(count = 0) }

        val outcome = quitter().quitForced(null, TIMEOUT_MS)

        assertEquals(QuitOutcome.Forced(app, closedWindows = 1), outcome)
        assertEquals(listOf(app), stopped)
    }

    @Test
    fun `stops an app still running at the timeout with force`() {
        exitAtMs = null

        val outcome = quitter().quitForced(null, TIMEOUT_MS)

        assertEquals(QuitOutcome.ForcedAtTimeout(app, TIMEOUT_MS, closedWindows = 1), outcome)
        assertEquals(listOf(app), stopped)
    }

    @Test
    fun `does not stop an app that quit with force`() {
        val outcome = quitter().quitForced(null, TIMEOUT_MS)

        assertEquals(QuitOutcome.Quit(app, closedWindows = 1), outcome)
        assertEquals(emptyList<PortFile>(), stopped)
    }

    @Test
    fun `never stops a kept-running app without force`() {
        exitAtMs = null
        windowsAnswer = { windowList(count = 0) }

        quitter().quit(null, TIMEOUT_MS)

        assertEquals(emptyList<PortFile>(), stopped)
    }

    @Test
    fun `reports a quit when the app exits before the stop`() {
        exitAtMs = null
        windowsAnswer = { windowList(count = 0) }
        exitBeforeTheStop()

        val outcome = quitter().quitForced(null, TIMEOUT_MS)

        assertEquals(QuitOutcome.Quit(app, closedWindows = 1), outcome)
    }

    @Test
    fun `reports a failed stop`() {
        exitAtMs = null
        windowsAnswer = { windowList(count = 0) }
        failTheStop()

        val outcome = quitter().quitForced(null, TIMEOUT_MS) as QuitOutcome.Failed

        assertEquals(ExitCode.CHECK_FAILED, outcome.failure.exitCode)
        assertTrue(outcome.failure.message.contains("did not stop even when forced"), outcome.failure.message)
    }

    @Test
    fun `keeps waiting while a window shows`() {
        exitAtMs = 5_000L

        assertEquals(QuitOutcome.Quit(app, closedWindows = 1), quitter().quit(null, TIMEOUT_MS))
        assertEquals(5_000L, nowMs)
    }

    @Test
    fun `resets when a window reappears`() {
        exitAtMs = 2_000L
        windowsAnswer = { windowList(count = if (nowMs == 1_000L) 1 else 0) }

        assertEquals(QuitOutcome.Quit(app, closedWindows = 1), quitter().quit(null, TIMEOUT_MS))
    }

    @Test
    fun `reports quit when the process exits`() {
        exitAtMs = 500L
        windowsAnswer = { windowList(count = 0) }

        assertEquals(QuitOutcome.Quit(app, closedWindows = 1), quitter().quit(null, TIMEOUT_MS))
    }

    @Test
    fun `keeps waiting for the exit when the agent stops answering`() {
        exitAtMs = 3_000L
        windowsAnswer = { ClientResult.Unreachable("the agent closed the connection") }

        assertEquals(QuitOutcome.Quit(app, closedWindows = 1), quitter().quit(null, TIMEOUT_MS))
        assertEquals(3_000L, nowMs)
    }

    @Test
    fun `ends at the timeout when the window poll is slow to answer`() {
        exitAtMs = null
        windowsAnswer = { readTimeoutMs ->
            nowMs += readTimeoutMs
            ClientResult.Unreachable("no answer in ${readTimeoutMs}ms")
        }

        val outcome = quitter().quit(null, SHORT_TIMEOUT_MS)

        assertEquals(QuitOutcome.StillRunning(app, SHORT_TIMEOUT_MS, closedWindows = 1), outcome)
        assertEquals(SHORT_TIMEOUT_MS, nowMs)
    }

    @Test
    fun `ends at the timeout when the agent is slow to answer anything after the quit`() {
        exitAtMs = null
        isInfoSlowAfterQuit = true
        windowsAnswer = { readTimeoutMs ->
            nowMs += readTimeoutMs
            ClientResult.Unreachable("no answer in ${readTimeoutMs}ms")
        }

        val outcome = quitter().quit(null, SHORT_TIMEOUT_MS)

        assertEquals(QuitOutcome.StillRunning(app, SHORT_TIMEOUT_MS, closedWindows = 1), outcome)
        assertEquals(SHORT_TIMEOUT_MS, nowMs)
    }

    @Test
    fun `counts a dropped connection as asked`() {
        quitAnswer = ClientResult.Unreachable("the agent closed the connection")

        assertEquals(QuitOutcome.Quit(app, closedWindows = null), quitter().quit(null, TIMEOUT_MS))
    }

    @Test
    fun `removes a port file left behind`() {
        isPortFileLeft = true

        quitter().quit(null, TIMEOUT_MS)

        assertEquals(listOf(app), removed)
    }

    @Test
    fun `fails for an agent too old for quit`() {
        agentInfo = agentInfo.copy(commands = SLICE_ONE_COMMANDS)

        val outcome = quitter().quit(null, TIMEOUT_MS) as QuitOutcome.Failed

        assertEquals(ExitCode.NO_APP, outcome.failure.exitCode)
        assertTrue(outcome.failure.message.contains(COMMAND_QUIT), outcome.failure.message)
    }

    @Test
    fun `fails when the app cannot be reached`() {
        quitAnswer = ClientResult.Refused("connection refused")

        val outcome = quitter().quit(null, TIMEOUT_MS)

        assertEquals(ExitCode.NO_APP, (outcome as QuitOutcome.Failed).failure.exitCode)
    }

    private fun quitter(): AppQuitter = AppQuitter(quitTools())
}
