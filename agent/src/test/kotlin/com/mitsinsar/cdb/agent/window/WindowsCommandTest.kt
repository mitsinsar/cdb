package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WindowsCommandTest {
    private val edtRunner = EdtRunner(EDT_TIMEOUT_MS, System::nanoTime)
    private val connectedClient = ClientLink { false }

    @Test
    fun `lists every showing window`() {
        val main = FakeWindowHandle(FakeWindowState(title = "cdb sample"))
        val dialog = FakeWindowHandle(FakeWindowState(title = "Dialog"), owner = main)
        val showing = listOf(main, dialog)
        val command = WindowsCommand(edtRunner) { showing }

        val outcome = command.handle(Command.ListWindows, connectedClient)

        val expected = describeWindows(showing).map { window -> window.info }
        assertEquals(Outcome.Success(CommandResult.WindowList(expected)), outcome)
    }

    @Test
    fun `lists nothing when no window is showing`() {
        val command = WindowsCommand(edtRunner) { emptyList() }

        val outcome = command.handle(Command.ListWindows, connectedClient)

        assertEquals(Outcome.Success(CommandResult.WindowList(emptyList())), outcome)
    }
}
