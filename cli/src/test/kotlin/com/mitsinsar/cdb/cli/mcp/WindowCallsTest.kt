package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.window.MAIN_WINDOW
import com.mitsinsar.cdb.cli.window.SAVE_DIALOG
import com.mitsinsar.cdb.cli.window.WINDOW_INFO
import com.mitsinsar.cdb.cli.window.WindowsPrinter
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.mcp.tools.cdb.WindowAction
import com.mitsinsar.cdb.mcp.tools.cdb.WindowPosition
import com.mitsinsar.cdb.mcp.tools.cdb.WindowRequest
import com.mitsinsar.cdb.mcp.tools.cdb.WindowsRequest
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.WindowRefusal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private val NOTES = samplePortFile(pid = 101, name = "Notes")

class WindowCallsTest {
    @TempDir
    lateinit var home: Path

    private val sent = mutableListOf<Command>()
    private val infoAnswer = ClientResult.Answered(Response.Outcome.Success(WINDOW_INFO))
    private val windowsWithDialog = CommandResult.WindowList(listOf(MAIN_WINDOW, SAVE_DIALOG))

    @Test
    fun `answers the window lines and json`() {
        val answer = tools(CommandResult.WindowList(listOf(MAIN_WINDOW))).windows(WindowsRequest())

        val expected =
            ToolAnswer.Succeeded(
                "0  frame  \"cdb sample\"  -20000,-20000 900x400  scale 2",
                WindowsPrinter.json(NOTES, listOf(MAIN_WINDOW)),
            )
        assertEquals(expected, answer)
    }

    @Test
    fun `answers a moved window`() {
        val moved = MAIN_WINDOW.copy(bounds = MAIN_WINDOW.bounds.copy(x = -19_000.0, y = -19_500.0))

        val answer = tools(CommandResult.WindowChanged(moved)).window(move(-19_000, -19_500))

        assertEquals(
            "Moved window 0 \"cdb sample\" of Notes (pid 101) to -19000,-19500.",
            (answer as ToolAnswer.Succeeded).text,
        )
        assertEquals(listOf<Command>(Command.ChangeWindow(null, WindowChange.Move(-19_000, -19_500))), sent)
    }

    @Test
    fun `answers a window that did not move as an error`() {
        val answer = tools(CommandResult.WindowChanged(MAIN_WINDOW)).window(move(-100, -100))

        val expected =
            "Window 0 \"cdb sample\" of Notes (pid 101) is at -20000,-20000, not -100,-100: " +
                "the system kept it there, for example to keep it on a screen."
        assertEquals(ToolAnswer.Failed(expected), answer)
    }

    @Test
    fun `names the modal dialog that keeps the focus`() {
        val answer =
            toolsAnswering { command ->
                if (command == Command.ListWindows) return@toolsAnswering windowsWithDialog
                CommandResult.WindowChanged(MAIN_WINDOW)
            }.window(WindowRequest(action = WindowAction.FOCUS))

        val expected =
            "Window 0 \"cdb sample\" of Notes (pid 101) did not get keyboard focus: " +
                "window 1 \"Save changes?\" is a modal dialog, " +
                "and it keeps the focus until it is answered or closed. " +
                "Run cdb windows -a 101 to see it."
        assertEquals(ToolAnswer.Failed(expected), answer)
    }

    @Test
    fun `names the window parameter when several windows are showing`() {
        val several = AgentError.Ambiguous(emptyList(), listOf(MAIN_WINDOW, SAVE_DIALOG))

        val answer = tools(Response.Outcome.Failure(several)).window(move(10, 10))

        val expected =
            "Notes (pid 101) has 2 windows; name one with \"window\":\n" +
                "  0  frame   \"cdb sample\"\n" +
                "  1  dialog  \"Save changes?\""
        assertEquals(ToolAnswer.Failed(expected), answer)
    }

    @Test
    fun `answers a refused minimise as an error`() {
        val refused = CommandResult.WindowRefused(SAVE_DIALOG, WindowRefusal.NOT_A_FRAME)

        val answer = tools(refused).window(WindowRequest(window = "1", action = WindowAction.MINIMISE))

        val expected =
            "Window 1 \"Save changes?\" of Notes (pid 101) is a dialog, and only frames can be minimised or " +
                "restored. Minimise window 0, which owns it."
        assertEquals(ToolAnswer.Failed(expected), answer)
        assertEquals(listOf<Command>(Command.ChangeWindow(WindowSelector.ByIndex(1), WindowChange.Minimise)), sent)
    }

    @Test
    fun `closes a window with the default timeout`() {
        val answer =
            tools(CommandResult.WindowClosed(SAVE_DIALOG, isClosed = true))
                .window(WindowRequest(window = "Save changes?", action = WindowAction.CLOSE))

        assertEquals("Closed window 1 \"Save changes?\" of Notes (pid 101).", (answer as ToolAnswer.Succeeded).text)
        val close = Command.ChangeWindow(WindowSelector.ByTitle("Save changes?"), WindowChange.Close(5_000))
        assertEquals(listOf<Command>(close), sent)
    }

    @Test
    fun `answers that the app exited when the close answer was lost`() {
        writePortFile(home, NOTES)
        val tools =
            cliToolsAnswering(home, hasExited = true) { command ->
                if (command == Command.Info) return@cliToolsAnswering infoAnswer
                ClientResult.Unreachable("the agent closed the connection")
            }

        val answer = tools.window(WindowRequest(window = "0", action = WindowAction.CLOSE))

        val succeeded = answer as ToolAnswer.Succeeded
        assertEquals("Closed window 0 of Notes (pid 101); the app exited.", succeeded.text)
        val json = "{\"name\":\"Notes\",\"pid\":101,\"window\":null,\"closed\":true,\"appExited\":true}"
        assertEquals(json, succeeded.json.toJsonText())
    }

    @Test
    fun `answers a window still open after closing as an error`() {
        val answer =
            tools(CommandResult.WindowClosed(SAVE_DIALOG, isClosed = false))
                .window(WindowRequest(window = "1", action = WindowAction.CLOSE, timeoutMs = 2_000))

        val expected =
            "Window 1 \"Save changes?\" of Notes (pid 101) is still open 2s after it was asked to close. " +
                "It may be asking something, such as whether to save: run cdb windows -a 101 to see what it shows."
        assertEquals(ToolAnswer.Failed(expected), answer)
    }

    @Test
    fun `fails loudly when a close reaches the change path`() {
        val runner =
            CommandRunner(RunnerSetup(allAliveAppDirectory(home), MCP_PARAMETER_NAMES, MemoryMarkStore())) { _, _, _ ->
                infoAnswer
            }

        assertThrows<IllegalStateException> { changeWindow(WindowRequest(action = WindowAction.CLOSE), runner) }
    }

    private fun move(
        x: Int,
        y: Int,
    ): WindowRequest = WindowRequest(action = WindowAction.MOVE, position = WindowPosition(x, y))

    private fun tools(result: CommandResult): CliCdbTools = tools(Response.Outcome.Success(result))

    private fun tools(outcome: Response.Outcome): CliCdbTools {
        writePortFile(home, NOTES)
        return cliToolsAnswering(home) { command ->
            if (command == Command.Info) return@cliToolsAnswering infoAnswer
            sent.add(command)
            ClientResult.Answered(outcome)
        }
    }

    private fun toolsAnswering(answer: (Command) -> CommandResult): CliCdbTools {
        writePortFile(home, NOTES)
        return cliToolsAnswering(home) { command ->
            if (command == Command.Info) return@cliToolsAnswering infoAnswer
            ClientResult.Answered(Response.Outcome.Success(answer(command)))
        }
    }
}
