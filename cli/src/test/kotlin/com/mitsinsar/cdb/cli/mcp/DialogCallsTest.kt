package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.NotFoundRefusal
import com.mitsinsar.cdb.cli.describeNotFound
import com.mitsinsar.cdb.cli.dialog.DIALOG_INFO
import com.mitsinsar.cdb.cli.dialog.DialogPrinter
import com.mitsinsar.cdb.cli.dialog.FILES_NOT_SET_NOTE
import com.mitsinsar.cdb.cli.dialog.LINUX_OS_NAME
import com.mitsinsar.cdb.cli.dialog.MAC_OS_NAME
import com.mitsinsar.cdb.cli.dialog.MAC_PANEL_NOTE
import com.mitsinsar.cdb.cli.dialog.OPEN_DIALOG
import com.mitsinsar.cdb.cli.dialog.OTHER_PANEL_NOTE
import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.cli.window.WINDOW_INFO
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.mcp.tools.cdb.DialogCancelRequest
import com.mitsinsar.cdb.mcp.tools.cdb.DialogChooseRequest
import com.mitsinsar.cdb.mcp.tools.cdb.DumpRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.mcp.tools.cdb.WindowAction
import com.mitsinsar.cdb.mcp.tools.cdb.WindowRequest
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.WindowRefusal
import com.mitsinsar.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private val NOTES = samplePortFile(pid = 101, name = "Notes")
private val ALL_COMMANDS_INFO = DIALOG_INFO.copy(commands = (DIALOG_INFO.commands + WINDOW_INFO.commands).distinct())
private const val DIALOG_ANSWER_HINT = "Answer it with dialog-choose or dialog-cancel."

class DialogCallsTest {
    @TempDir
    lateinit var home: Path

    private val sent = mutableListOf<Command>()

    @Test
    fun `answers with the chosen paths and the panel note`() {
        val chosen = CommandResult.FileDialogChosen(OPEN_DIALOG, listOf("/a.txt", "/b.txt"), areFilesSet = true)

        val answer =
            tools(
                chosen,
            ).dialogChoose(DialogChooseRequest(window = "Open", paths = listOf("/a.txt", "/b.txt")))

        val expected = "Chose /a.txt, /b.txt in \"Open\"\n$MAC_PANEL_NOTE"
        assertEquals(expected, (answer as ToolAnswer.Succeeded).text)
        assertEquals(DialogPrinter.choseJson(NOTES, chosen).toJsonText(), answer.json.toJsonText())
        val choose = Command.DialogChoose(WindowSelector.ByTitle("Open"), listOf("/a.txt", "/b.txt"))
        assertEquals(listOf<Command>(choose), sent)
    }

    @Test
    fun `names the system dialog note on other systems`() {
        val chosen = CommandResult.FileDialogChosen(OPEN_DIALOG, listOf("/a.txt"), areFilesSet = true)

        val answer = tools(chosen, LINUX_OS_NAME).dialogChoose(DialogChooseRequest(paths = listOf("/a.txt")))

        assertEquals("Chose /a.txt in \"Open\"\n$OTHER_PANEL_NOTE", (answer as ToolAnswer.Succeeded).text)
    }

    @Test
    fun `adds the files note when the dialog's files could not be set`() {
        val chosen = CommandResult.FileDialogChosen(OPEN_DIALOG, listOf("/a.txt"), areFilesSet = false)

        val answer = tools(chosen).dialogChoose(DialogChooseRequest(paths = listOf("/a.txt")))

        assertTrue((answer as ToolAnswer.Succeeded).text.endsWith("\n$FILES_NOT_SET_NOTE"), answer.text)
    }

    @Test
    fun `cancels`() {
        val cancelled = CommandResult.FileDialogCancelled(OPEN_DIALOG)

        val answer = tools(cancelled).dialogCancel(DialogCancelRequest(window = "0"))

        assertEquals("Cancelled \"Open\"\n$MAC_PANEL_NOTE", (answer as ToolAnswer.Succeeded).text)
        assertEquals(DialogPrinter.cancelledJson(NOTES, cancelled).toJsonText(), answer.json.toJsonText())
        assertEquals(listOf<Command>(Command.DialogCancel(WindowSelector.ByIndex(0))), sent)
    }

    @Test
    fun `answers that no file dialog is open as an error`() {
        val missing = AgentError.NotFound(listOf("Main"), MissingSubject.FILE_DIALOG)

        val answer = tools(missing).dialogCancel(DialogCancelRequest())

        assertEquals(ToolAnswer.Failed("No file dialog open in Notes (pid 101). Showing: \"Main\""), answer)
    }

    @Test
    fun `names the dialog tools in the file dialog hint of a refused close`() {
        val refused = CommandResult.WindowRefused(OPEN_DIALOG, WindowRefusal.FILE_DIALOG)

        val answer = tools(refused).window(WindowRequest(window = "Open", action = WindowAction.CLOSE))

        assertEquals(ToolAnswer.Failed(hintFor("Open")), answer)
        assertEquals(listOf<Command>(closeOf("Open")), sent)
    }

    @Test
    fun `names the dialog tools in the file dialog hint of a refused change`() {
        val refused = CommandResult.WindowRefused(OPEN_DIALOG, WindowRefusal.FILE_DIALOG)

        val answer = tools(refused).window(WindowRequest(window = "Open", action = WindowAction.FOCUS))

        assertEquals(ToolAnswer.Failed(hintFor("Open")), answer)
    }

    @Test
    fun `names the dialog tools in the hint of an element miss inside a file dialog`() {
        val error = AgentError.NotFound(emptyList(), reason = NotFoundReason.IN_FILE_DIALOG)
        val refusal = NotFoundRefusal(NOTES, Command.Dump(null), error)

        val message = describeNotFound(refusal, MCP_PARAMETER_NAMES)

        assertTrue(
            message.endsWith("\nThe window is a native file dialog; cdb cannot read inside it. $DIALOG_ANSWER_HINT"),
        )
        assertFalse(message.contains("cdb dialog"), message)
    }

    @Test
    fun `adds the file dialog hint to the text of a dump, not to its json`() {
        val tree = CommandResult.TreeResult(listOf(WindowTree(0, "Open", sampleNode(), isFileDialog = true)), true)

        val answer = tools(tree).dump(DumpRequest()) as ToolAnswer.Succeeded

        assertTrue(answer.text.endsWith("\n${hintFor("Open")}"), answer.text)
        assertFalse(answer.json.toJsonText().contains("native file dialog"), answer.json.toJsonText())
    }

    @Test
    fun `adds no file dialog hint to a dump of ordinary windows`() {
        val tree = CommandResult.TreeResult(listOf(WindowTree(0, "Main", sampleNode())), true)

        val answer = tools(tree).dump(DumpRequest()) as ToolAnswer.Succeeded

        assertFalse(answer.text.contains("native file dialog"), answer.text)
    }

    private fun hintFor(title: String): String =
        "\"$title\" is a native file dialog; cdb cannot read inside it. $DIALOG_ANSWER_HINT"

    private fun closeOf(title: String) = Command.ChangeWindow(WindowSelector.ByTitle(title), WindowChange.Close(5_000))

    private fun tools(
        result: CommandResult,
        osName: String = MAC_OS_NAME,
    ): CliCdbTools = tools(Response.Outcome.Success(result), osName)

    private fun tools(error: AgentError): CliCdbTools = tools(Response.Outcome.Failure(error), MAC_OS_NAME)

    private fun tools(
        outcome: Response.Outcome,
        osName: String,
    ): CliCdbTools {
        writePortFile(home, NOTES)
        val info = ClientResult.Answered(Response.Outcome.Success(ALL_COMMANDS_INFO))
        return cliToolsOnSystem(home, osName) { command ->
            if (command == Command.Info) return@cliToolsOnSystem info
            sent.add(command)
            ClientResult.Answered(outcome)
        }
    }
}
