package com.mitsinsar.cdb.agent.dialog

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.filedialog.FileDialogAnswer
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.window.FakeWindowHandle
import com.mitsinsar.cdb.agent.window.FakeWindowState
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.window.FileDialogInfo
import com.mitsinsar.cdb.protocol.window.FileDialogMode
import com.mitsinsar.cdb.protocol.window.WindowKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DialogCancelCommandTest {
    private val info = FileDialogInfo(FileDialogMode.OPEN, directory = null, file = null, allowsSeveral = false)
    private val owner = FakeWindowHandle(FakeWindowState(title = "cdb sample"))
    private val dialog =
        FakeWindowHandle(FakeWindowState(title = "Open", kind = WindowKind.DIALOG, fileDialog = info), owner)

    @Test
    fun `cancels the dialog and focuses its owner`() {
        val showing = listOf(owner, dialog)
        val command = DialogCancelCommand(EdtRunner(EDT_TIMEOUT_MS, System::nanoTime)) { showing }

        val outcome = command.handle(Command.DialogCancel(window = null), ClientLink { false })

        val cancelled = (outcome as Outcome.Success).result as CommandResult.FileDialogCancelled
        assertEquals("Open", cancelled.window.title)
        assertEquals(listOf<FileDialogAnswer>(FileDialogAnswer.Cancelled), dialog.fileDialogAnswers)
        assertEquals(listOf("bringToFrontAndFocus"), owner.calls)
    }
}
