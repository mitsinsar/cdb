package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.cli.quit.AppQuitter
import com.mitsinsar.cdb.cli.quit.QuitScenario
import com.mitsinsar.cdb.cli.quit.QuitText
import com.mitsinsar.cdb.mcp.tools.cdb.QuitRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val FORCED_REQUEST = QuitRequest(timeoutMs = 5_000L, force = true)

class QuitCallForceTest : QuitScenario() {
    @Test
    fun `answers that it stopped a kept-running app with force`() {
        keepRunningWithoutWindows()

        val answer = quit(FORCED_REQUEST) as ToolAnswer.Succeeded

        assertEquals(QuitText.forced(labelOf(app), closedWindows = 1), answer.text)
        assertEquals(listOf(app), stopped)
    }

    @Test
    fun `answers that it stopped an app that was still running at the timeout`() {
        exitAtMs = null

        val answer = quit(FORCED_REQUEST) as ToolAnswer.Succeeded

        assertEquals("${labelOf(app)} was still running after 5s, so cdb stopped it.", answer.text)
        assertEquals(listOf(app), stopped)
    }

    @Test
    fun `fails without force when the app keeps running`() {
        keepRunningWithoutWindows()

        val answer = quit(FORCED_REQUEST.copy(force = false))

        assertEquals(ToolAnswer.Failed(QuitText.keptRunning(labelOf(app), MCP_QUIT_NAMES)), answer)
        assertEquals(emptyList<Any>(), stopped)
    }

    @Test
    fun `reports a quit when the app exits before the stop`() {
        keepRunningWithoutWindows()
        exitBeforeTheStop()

        val answer = quit(FORCED_REQUEST) as ToolAnswer.Succeeded

        assertEquals(QuitText.quit(labelOf(app)), answer.text)
    }

    private fun keepRunningWithoutWindows() {
        exitAtMs = null
        windowsAnswer = { windowList(count = 0) }
    }

    private fun quit(request: QuitRequest): ToolAnswer = QuitCall(AppQuitter(quitTools())).quit(request)
}
