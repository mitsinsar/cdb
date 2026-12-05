package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.cli.quit.QuitText
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.mcp.tools.cdb.QuitRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.COMMAND_QUIT
import com.mitsinsar.cdb.protocol.request.COMMAND_WINDOWS
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val TIMEOUT_MS = 1_000L

class QuitCallTest {
    @TempDir
    lateinit var home: Path

    private val app = samplePortFile(pid = 4812L, name = "SampleAppKt")
    private val window = WindowInfo(0, "Main", WindowKind.FRAME, Bounds(0.0, 0.0, 100.0, 100.0), 1.0, emptyList(), null)

    @Test
    fun `answers the quit`() {
        val answer = quit(hasExited = true) as ToolAnswer.Succeeded

        assertEquals(QuitText.quit(labelOf(app)), answer.text)
    }

    @Test
    fun `fails when the app is still running`() {
        val answer = quit(hasExited = false)

        val message = QuitText.stillRunning(labelOf(app), app.pid, "1s")
        assertEquals(ToolAnswer.Failed(message), answer)
    }

    private fun quit(hasExited: Boolean): ToolAnswer {
        writePortFile(home, app)
        val tools = cliToolsAnswering(home, hasExited) { command -> answer(command) }
        return tools.quit(QuitRequest(timeoutMs = TIMEOUT_MS))
    }

    private fun answer(command: Command): ClientResult =
        when (command) {
            Command.Info -> {
                answered(
                    CommandResult.InfoResult(
                        "0.1.0",
                        1,
                        SLICE_ONE_COMMANDS + COMMAND_QUIT + COMMAND_WINDOWS,
                    ),
                )
            }

            Command.Quit -> {
                answered(CommandResult.QuitRequested(closedWindows = 1))
            }

            Command.ListWindows -> {
                answered(CommandResult.WindowList(listOf(window)))
            }

            else -> {
                error("Unexpected command $command")
            }
        }

    private fun answered(result: CommandResult): ClientResult = ClientResult.Answered(Response.Outcome.Success(result))
}
