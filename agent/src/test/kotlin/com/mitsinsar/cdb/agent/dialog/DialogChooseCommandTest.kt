package com.mitsinsar.cdb.agent.dialog

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.filedialog.FileDialogAnswer
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.window.FakeWindowHandle
import com.mitsinsar.cdb.agent.window.FakeWindowState
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.window.FileDialogInfo
import com.mitsinsar.cdb.protocol.window.FileDialogMode
import com.mitsinsar.cdb.protocol.window.WindowKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.awt.EventQueue
import java.io.File

private val chosenPath = absoluteTestPath("work", "a.txt")
private val missingPath = absoluteTestPath("work", "missing.txt")

class DialogChooseCommandTest {
    private val connectedClient = ClientLink { false }
    private val facts = FakePathFacts(files = setOf(chosenPath), folders = setOf(absoluteTestPath("work")))
    private val info = FileDialogInfo(FileDialogMode.OPEN, directory = null, file = null, allowsSeveral = false)
    private val owner = FakeWindowHandle(FakeWindowState(title = "cdb sample"))
    private val dialog =
        FakeWindowHandle(FakeWindowState(title = "Open", kind = WindowKind.DIALOG, fileDialog = info), owner)

    @Test
    fun `answers the dialog and focuses its owner`() {
        val outcome = choose(listOf(owner, dialog), listOf(chosenPath))

        val chosen = (outcome as Outcome.Success).result as CommandResult.FileDialogChosen
        assertEquals(listOf(chosenPath), chosen.paths)
        assertEquals(
            listOf<FileDialogAnswer>(FileDialogAnswer.Chosen(listOf(File(chosenPath)))),
            dialog.fileDialogAnswers,
        )
        assertEquals(listOf("bringToFrontAndFocus"), owner.calls)
    }

    @Test
    fun `reports whether the dialog's files were set`() {
        val outcome = choose(listOf(owner, dialog), listOf(chosenPath))

        val chosen = (outcome as Outcome.Success).result as CommandResult.FileDialogChosen
        assertEquals(true, chosen.areFilesSet)
    }

    @Test
    fun `changes nothing when a path is refused`() {
        val outcome = choose(listOf(owner, dialog), listOf(missingPath))

        assertEquals(Outcome.Failure(AgentError.BadRequest("No file at $missingPath")), outcome)
        assertEquals(emptyList<FileDialogAnswer>(), dialog.fileDialogAnswers)
        assertEquals(emptyList<String>(), owner.calls)
    }

    @Test
    fun `reports no file dialog when the dialog was closed before the command`() {
        dialog.state = dialog.state.copy(isShowing = false)

        val outcome = choose(listOf(owner, dialog), listOf(chosenPath))

        val expected = AgentError.NotFound(listOf("cdb sample"), MissingSubject.FILE_DIALOG)
        assertEquals(Outcome.Failure(expected), outcome)
    }

    @Test
    fun `reads path facts outside the event dispatch thread`() {
        val readOnDispatchThread = mutableListOf<Boolean>()
        val recordingFacts =
            object : PathFacts {
                override fun exists(path: String): Boolean =
                    true.also {
                        readOnDispatchThread +=
                            EventQueue.isDispatchThread()
                    }

                override fun isFolder(path: String): Boolean =
                    true.also {
                        readOnDispatchThread +=
                            EventQueue.isDispatchThread()
                    }
            }

        choose(listOf(owner, dialog), listOf(chosenPath), recordingFacts)

        assertEquals(listOf(false, false), readOnDispatchThread)
    }

    private fun choose(
        windows: List<FakeWindowHandle>,
        paths: List<String>,
        pathFacts: PathFacts = facts,
    ): Outcome {
        val showing = windows.filter { window -> window.isShowing }
        val command = DialogChooseCommand(EdtRunner(EDT_TIMEOUT_MS, System::nanoTime), { showing }, pathFacts)
        return command.handle(Command.DialogChoose(window = null, paths = paths), connectedClient)
    }
}
