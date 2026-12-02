package dev.cdb.cli.mcp

import dev.cdb.cli.client.ClientResult
import dev.cdb.cli.samplePortFile
import dev.cdb.cli.window.MAIN_WINDOW
import dev.cdb.cli.window.SAVE_DIALOG
import dev.cdb.cli.window.WINDOW_INFO
import dev.cdb.cli.window.WindowsPrinter
import dev.cdb.cli.writePortFile
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.mcp.tools.cdb.WindowAction
import dev.cdb.mcp.tools.cdb.WindowPosition
import dev.cdb.mcp.tools.cdb.WindowRequest
import dev.cdb.mcp.tools.cdb.WindowsRequest
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WindowChange
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import dev.cdb.protocol.response.WindowRefusal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private val NOTES = samplePortFile(pid = 101, name = "Notes")

class WindowCallsTest {
    @TempDir
    lateinit var home: Path

    private val sent = mutableListOf<Command>()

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

    private fun move(
        x: Int,
        y: Int,
    ): WindowRequest = WindowRequest(action = WindowAction.MOVE, position = WindowPosition(x, y))

    private fun tools(result: CommandResult): CliCdbTools = tools(Response.Outcome.Success(result))

    private fun tools(outcome: Response.Outcome): CliCdbTools {
        writePortFile(home, NOTES)
        return cliToolsAnswering(home) { command ->
            if (command ==
                Command.Info
            ) {
                return@cliToolsAnswering ClientResult.Answered(Response.Outcome.Success(WINDOW_INFO))
            }
            sent.add(command)
            ClientResult.Answered(outcome)
        }
    }
}
